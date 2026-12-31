package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.TimeStop;

/** A time bubble lasts so many seconds, whatever the hero does in it. */
@Mixin(Swiftthistle.TimeBubble.class)
abstract class BubbleMixin {
	@Inject(method = "processTime", at = @At("HEAD"), cancellable = true)
	private void spdcoop$clock(float time, CallbackInfo ci) { if (TimeStop.ignores()) ci.cancel(); }
}
