package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.TimeStop;

/** Notes when the hourglass takes a turn, to see who only stands there. */
@Mixin(TimekeepersHourglass.timeFreeze.class)
abstract class HourglassMixin {
	@Inject(method = "processTime", at = @At("HEAD"))
	private void spdcoop$took(float time, CallbackInfo ci) { TimeStop.took((TimekeepersHourglass.timeFreeze) (Object) this); }
}
