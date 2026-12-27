package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.base.Back;

/** Esc on the hero screen goes back one screen, also while its buttons are faded out. */
@Mixin(HeroSelectScene.class)
abstract class HeroSelectBackMixin {
	@Inject(method = "onBackPressed", at = @At("HEAD"), cancellable = true)
	private void spdcoop$oneBack(CallbackInfo ci) {
		Back.fromHeroes();
		ci.cancel();
	}
}
