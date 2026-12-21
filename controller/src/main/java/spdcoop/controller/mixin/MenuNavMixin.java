package spdcoop.controller.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.controller.MenuNav;

/** Menu scenes get pad highlight movement once; the listener is a singleton and stays registered. */
@Mixin(targets = {
		"com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene",
		"com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene",
		"com.shatteredpixel.shatteredpixeldungeon.scenes.StartScene" })
public abstract class MenuNavMixin {
	@Inject(method = "create", at = @At("TAIL"))
	private void spdcoop$attach(CallbackInfo ci) {
		MenuNav.attach();
	}
}