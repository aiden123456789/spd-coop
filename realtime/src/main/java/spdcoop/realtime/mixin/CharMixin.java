package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.Pace;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtChar;
import spdcoop.realtime.RtMob;

@Mixin(Char.class)
public abstract class CharMixin implements RtChar {
	@Shadow protected abstract void spend(float time);
	@Shadow public abstract float speed();

	@Override public void spdcoop$spend(float t) { spend(t); }

	/** One strike uses up the chance to surprise. */
	@Inject(method = "attack(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;FFF)Z", at = @At("RETURN"))
	private void spdcoop$struck(Char enemy, float multiplier, float bonus, float accuracy, CallbackInfoReturnable<Boolean> cir) {
		if (RealTime.active() && (Object) this instanceof Hero h && enemy instanceof RtMob m) m.spdcoop$ambush(h.id()).strike();
	}

	/**
	 * Every enemy step spends one turn just before its sprite moves. Give back all but the
	 * creature's step time (see {@link Pace}), and treat the step as breaking contact.
	 */
	@Inject(method = "moveSprite", at = @At("HEAD"))
	private void spdcoop$enemyStep(int from, int to, CallbackInfoReturnable<Boolean> cir) {
		if (!RealTime.active() || from == to || !((Object) this instanceof Mob) || RealTime.acting() != (Object) this) return;
		spend(-(1f - Pace.mobStep((Mob) (Object) this)) / speed());
		((RtMob) (Object) this).spdcoop$gate().disengage();
		((RtMob) (Object) this).spdcoop$stepped(from, RealTime.real());
	}
}
