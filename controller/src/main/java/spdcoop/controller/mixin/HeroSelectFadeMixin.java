package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.controller.MenuNav;

/** In a tall window the buttons fade away until the pointer is used. A controller brings them back too. */
@Mixin(HeroSelectScene.class)
abstract class HeroSelectFadeMixin {
	@Shadow private void resetFade() {}

	@Inject(method = "update", at = @At("HEAD"))
	private void spdcoop$back(CallbackInfo ci) { if (MenuNav.takeUsed()) resetFade(); }
}
