package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The arrow beside the start button on the hero screen goes back, like Esc. It used to hide everything but the picture. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene$5")
abstract class BackArrowMixin {
	@Inject(method = "onClick", at = @At("HEAD"), cancellable = true)
	private void spdcoop$back(CallbackInfo ci) {
		ShatteredPixelDungeon.switchScene(TitleScene.class);
		ci.cancel();
	}
}
