package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.Combat;
import spdcoop.realtime.RtMob;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.logic.Ambush;
import spdcoop.realtime.logic.AttackGate;
import spdcoop.realtime.logic.Beat;
import spdcoop.realtime.logic.TurnMeter;

@Mixin(Mob.class)
public abstract class MobMixin implements RtMob {
	@Unique private final AttackGate spdcoop$gate = new AttackGate();
	@Unique private final Beat spdcoop$beat = new Beat();
	@Unique private final TurnMeter spdcoop$turn = new TurnMeter();

	@Unique private float spdcoop$lastTurn = Float.NaN;
	@Unique private java.util.Map<String, double[]> spdcoop$carry;

	@Override public AttackGate spdcoop$gate() { return spdcoop$gate; }
	@Override public Beat spdcoop$beat() { return spdcoop$beat; }
	@Override public TurnMeter spdcoop$turn() { return spdcoop$turn; }
	@Unique private float spdcoop$turnSeconds = 1f;
	@Override public float spdcoop$turnSeconds() { return spdcoop$turnSeconds; }
	@Override public void spdcoop$turnSeconds(float s) { spdcoop$turnSeconds = s; }
	@Override public float spdcoop$lastTurn() { return spdcoop$lastTurn; }
	@Override public void spdcoop$lastTurn(float t) { spdcoop$lastTurn = t; }
	@Override public double[] spdcoop$carry(String field) {
		if (spdcoop$carry == null) spdcoop$carry = new java.util.HashMap<>();
		return spdcoop$carry.computeIfAbsent(field, k -> new double[1]);
	}

	@Unique private int spdcoop$steppedFrom = -1;
	@Unique private float spdcoop$steppedAt;
	@Override public int spdcoop$steppedFrom() { return spdcoop$steppedFrom; }
	@Override public float spdcoop$steppedAt() { return spdcoop$steppedAt; }
	@Override public void spdcoop$stepped(int from, float at) {
		spdcoop$steppedFrom = from;
		spdcoop$steppedAt = at;
		spdcoop$soon = true;
	}

	@Unique private boolean spdcoop$soon, spdcoop$atOnce;
	@Override public void spdcoop$provoke() { spdcoop$soon = true; }
	@Override public boolean spdcoop$strikesAtOnce() { return spdcoop$atOnce; }
	@Override public void spdcoop$turnBegins() {
		spdcoop$atOnce = spdcoop$soon;
		spdcoop$soon = false;
	}

	@Unique private java.util.Map<Integer, Ambush> spdcoop$ambushes;
	@Override public Ambush spdcoop$ambush(int hero) {
		if (spdcoop$ambushes == null) spdcoop$ambushes = new java.util.HashMap<>();
		return spdcoop$ambushes.computeIfAbsent(hero, k -> new Ambush());
	}

	/** A chance to surprise this enemy lasts until someone moves. */
	@Inject(method = "surprisedBy(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;Z)Z", at = @At("RETURN"), cancellable = true)
	private void spdcoop$stillSurprised(Char enemy, boolean attacking, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() || !RealTime.active() || Combat.watching() || !(enemy instanceof Hero h)) return;
		if (attacking && !h.canSurpriseAttack()) return;
		if (spdcoop$ambush(h.id()).open(((Mob) (Object) this).pos, h.pos)) cir.setReturnValue(true);
	}

	/** Melee hits land at the start of the swing, as in the online version. */
	@Redirect(method = "doAttack", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/sprites/CharSprite;attack(I)V"))
	private void spdcoop$swingSprite(CharSprite sprite, int cell) {
		Combat.swingSprite(sprite, cell, (Mob) (Object) this);
	}
}
