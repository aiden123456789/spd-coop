package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Lives;

/** An extra life brings the hero back to the stairs, and not to anywhere on the floor as an ankh does. */
@Mixin(InterlevelScene.class)
abstract class RiseMixin {
	@Inject(method = "resurrect", at = @At("HEAD"), cancellable = true)
	private void spdcoop$stairs(CallbackInfo ci) {
		if (!Lives.begun()) return;
		Lives.rise();
		ci.cancel();
	}
}
