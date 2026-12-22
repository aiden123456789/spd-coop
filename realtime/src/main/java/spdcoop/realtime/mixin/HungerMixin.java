package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtHero;

/** Hunger follows what the hero does, not the clock: a turn's worth for each turn an action would take. */
@Mixin(Hunger.class)
abstract class HungerMixin extends Buff {
	/** How often it looks for turns to count, often enough to keep up with a running hero. */
	@Unique private static final float SPDCOOP$LOOK = 0.05f;

	@Inject(method = "act", at = @At("HEAD"), cancellable = true)
	private void spdcoop$perAction(CallbackInfoReturnable<Boolean> cir) {
		if (!RealTime.active() || !(target instanceof RtHero h) || !target.isAlive()) return;
		if (h.spdcoop$turns() >= 1) {
			h.spdcoop$turns(h.spdcoop$turns() - 1);
			return;
		}
		spend(SPDCOOP$LOOK);
		cir.setReturnValue(true);
	}

	@ModifyArg(method = "act", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/buffs/Hunger;spend(F)V"))
	private float spdcoop$lookAgain(float turn) {
		return RealTime.active() && target instanceof RtHero ? SPDCOOP$LOOK : turn;
	}
}
