package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.SupporterScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.Pages;

/** Support for Evan, whose game this is made from, and for this project. */
@Mixin(SupporterScene.class)
abstract class SupporterSceneMixin extends PixelScene {
	@Inject(method = "create", at = @At("HEAD"), cancellable = true)
	private void spdcoop$ours(CallbackInfo ci) {
		super.create();
		Pages.support(this);
		ci.cancel();
	}
}
