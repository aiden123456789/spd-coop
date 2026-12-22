package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.api.AttackMode;
import spdcoop.api.Balance;
import spdcoop.realtime.Combat;
import spdcoop.realtime.HeroInput;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtHero;
import spdcoop.realtime.logic.AttackGate;
import spdcoop.realtime.logic.PressBuffer;
import spdcoop.realtime.logic.RestRegen;

@Mixin(Hero.class)
public abstract class HeroMixin implements RtHero {
	@Shadow private boolean actAttack(HeroAction.Attack action) { throw new AssertionError(); }
	@Shadow private void ready() { throw new AssertionError(); }

	@Unique private AttackGate spdcoop$weapon = new AttackGate();
	@Unique private final PressBuffer spdcoop$presses = new PressBuffer(0.25f);
	@Unique private RestRegen spdcoop$rest = new RestRegen(2f, 3f);
	@Unique private HeroInput spdcoop$input;
	@Unique private float spdcoop$bodyUntil;
	@Unique private int spdcoop$tapped = -1;
	@Unique private int spdcoop$current = -1;
	@Unique private int spdcoop$lastPos = -1;
	@Unique private float spdcoop$refreshAt;

	@Override public AttackGate spdcoop$weapon() { return spdcoop$weapon; }
	@Override public float spdcoop$bodyUntil() { return spdcoop$bodyUntil; }
	@Override public PressBuffer spdcoop$presses() { return spdcoop$presses; }
	@Override public RestRegen spdcoop$rest() { return spdcoop$rest; }
	@Override public HeroInput spdcoop$input() { return spdcoop$input; }
	@Override public void spdcoop$input(HeroInput input) { spdcoop$input = input; }
	@Override public int spdcoop$tapped() { return spdcoop$tapped; }
	@Override public void spdcoop$tapped(int id) { spdcoop$tapped = id; }
	@Override public int spdcoop$current() { return spdcoop$current; }
	@Override public void spdcoop$current(int id) { spdcoop$current = id; }
	@Override public int spdcoop$lastPos() { return spdcoop$lastPos; }
	@Override public void spdcoop$lastPos(int pos) { spdcoop$lastPos = pos; }
	@Override public float spdcoop$refreshAt() { return spdcoop$refreshAt; }
	@Override public void spdcoop$refreshAt(float w) { spdcoop$refreshAt = w; }
	@Override public boolean spdcoop$swing(HeroAction.Attack action) { return actAttack(action); }

	@Override
	public void spdcoop$resetClocks() {
		spdcoop$weapon = new AttackGate();
		spdcoop$rest = new RestRegen(2f, 3f);
		spdcoop$presses.clear();
		spdcoop$bodyUntil = 0;
		spdcoop$refreshAt = 0;
		spdcoop$lastPos = -1; // the first rest check then counts as a move, so no healing is back-dated
	}

	/** Anything that takes the hero's time also keeps the body busy, even while time is frozen. */
	@Inject(method = "spendConstant", at = @At("HEAD"))
	private void spdcoop$busy(float time, CallbackInfo ci) {
		if (RealTime.active() && time > 0) spdcoop$bodyUntil = Math.max(spdcoop$bodyUntil, RealTime.real() + time);
	}

	@ModifyArg(method = "getCloser", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;spend(F)V"))
	private float spdcoop$walk(float time) {
		return RealTime.active() ? time * Balance.get().heroStep() : time;
	}

	@ModifyArg(method = "actMove", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;spendAndNext(F)V"))
	private float spdcoop$trample(float time) {
		return RealTime.active() ? time * Balance.get().heroStep() : time;
	}

	/** A click on an enemy in reach: honour the attack mode and the weapon's cooldown. */
	@Inject(method = "actAttack", at = @At("HEAD"), cancellable = true)
	private void spdcoop$click(HeroAction.Attack action, CallbackInfoReturnable<Boolean> cir) {
		if (!RealTime.active() || Combat.swinging() || action.target == null) return;
		Hero self = (Hero) (Object) this;
		Char target = action.target;
		spdcoop$tapped = target.id();
		if (!(target.isAlive() && self.canAttack(target) && target.invisible == 0)) return; // walk up to it
		float now = RealTime.world();
		if (Combat.mode(self) == AttackMode.OFF) {
			ready();
			cir.setReturnValue(false);
		} else if (!spdcoop$weapon.ready(now)) {
			spdcoop$presses.press(now, target.id());
			ready();
			cir.setReturnValue(false);
		}
	}

	@Redirect(method = "actAttack", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/sprites/CharSprite;attack(I)V"))
	private void spdcoop$swingSprite(CharSprite sprite, int cell) {
		Combat.swingSprite(sprite, cell, (Hero) (Object) this);
	}

	/** The swing's delay starts the weapon cooldown instead of taking the hero's turn. */
	@Redirect(method = "onAttackComplete", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;spend(F)V"))
	private void spdcoop$weaponDelay(Hero self, float delay) {
		if (!RealTime.active()) {
			self.spend(delay);
			return;
		}
		spdcoop$weapon.attacked(RealTime.world(), Combat.heroWeaponDelay(self, delay));
	}

	/** Taking damage does not stop a held movement key in real time. */
	@Redirect(method = "interrupt", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;resetKeyHold()V"))
	private void spdcoop$keepKeyHold() {
		if (!RealTime.active()) com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.resetKeyHold();
	}
}
