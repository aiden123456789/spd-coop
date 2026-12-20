package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.api.Balance;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtChar;
import spdcoop.realtime.RtMob;

@Mixin(Char.class)
public abstract class CharMixin implements RtChar {
	@Shadow protected abstract void spend(float time);
	@Shadow public abstract float speed();

	@Override public void spdcoop$spend(float t) { spend(t); }

	/**
	 * Every enemy step spends one turn just before its sprite moves. Give back all but the
	 * online version's step time (0.3 s), and treat the step as breaking contact.
	 */
	@Inject(method = "moveSprite", at = @At("HEAD"))
	private void spdcoop$enemyStep(int from, int to, CallbackInfoReturnable<Boolean> cir) {
		if (!RealTime.active() || from == to || !((Object) this instanceof Mob) || RealTime.acting() != (Object) this) return;
		spend(-(1f - Balance.get().enemyStep()) / speed());
		((RtMob) (Object) this).spdcoop$gate().disengage();
	}
}
