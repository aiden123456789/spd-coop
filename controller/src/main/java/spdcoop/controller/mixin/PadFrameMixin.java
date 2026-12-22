package spdcoop.controller.mixin;

import com.watabou.input.InputHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.controller.Pads;

/** Reads the controller each frame, just before the game deals with its input. */
@Mixin(InputHandler.class)
abstract class PadFrameMixin {
	@Inject(method = "processAllEvents", at = @At("HEAD"))
	private void spdcoop$read(CallbackInfo ci) { Pads.frame(); }
}
