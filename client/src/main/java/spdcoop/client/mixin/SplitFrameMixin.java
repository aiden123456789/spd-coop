package spdcoop.client.mixin;

import com.watabou.input.InputHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.split.Guest;
import spdcoop.client.split.Splitscreen;

/** Once a frame: what the windows of several players on one computer have to tell each other. */
@Mixin(InputHandler.class)
abstract class SplitFrameMixin {
	@Inject(method = "processAllEvents", at = @At("HEAD"))
	private void spdcoop$split(CallbackInfo ci) {
		if (Splitscreen.guest()) Guest.frame();
		else Splitscreen.frame();
	}
}
