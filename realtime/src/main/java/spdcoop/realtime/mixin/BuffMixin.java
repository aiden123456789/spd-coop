package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TargetActTriggerBuff;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.RtActor;
import spdcoop.realtime.TurnsLeft;

/** Effects show whole turns. The second class has its own way of counting them. */
@Mixin({Buff.class, TargetActTriggerBuff.class})
abstract class BuffMixin {
	@Inject(method = "visualcooldown", at = @At("HEAD"), cancellable = true)
	private void spdcoop$whole(CallbackInfoReturnable<Float> cir) {
		if (TurnsLeft.counts()) cir.setReturnValue(TurnsLeft.until(((RtActor) this).spdcoop$rtTime() - Actor.now()));
	}
}
