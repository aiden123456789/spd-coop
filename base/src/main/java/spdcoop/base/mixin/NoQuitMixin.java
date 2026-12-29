package spdcoop.base.mixin;

import com.watabou.noosa.Scene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Going back from a screen with nowhere to go back to, which is the title, closed the whole game. Only its exit button does that now. */
@Mixin(Scene.class)
abstract class NoQuitMixin {
	@Inject(method = "onBackPressed", at = @At("HEAD"), cancellable = true)
	private void spdcoop$stay(CallbackInfo ci) { ci.cancel(); }
}
