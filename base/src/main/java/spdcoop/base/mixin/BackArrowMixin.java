package spdcoop.base.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.base.Back;

/** The arrow beside the start button on the hero screen goes back, like Esc. It used to hide everything but the picture. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene$5")
abstract class BackArrowMixin {
	@Inject(method = "onClick", at = @At("HEAD"), cancellable = true)
	private void spdcoop$back(CallbackInfo ci) {
		Back.fromHeroes();
		ci.cancel();
	}
}
