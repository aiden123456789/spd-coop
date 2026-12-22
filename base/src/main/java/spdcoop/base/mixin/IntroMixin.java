package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * There is no tutorial mode: it hides the doors of the first room, most of the screen and some
 * menu buttons until the guidebook is read. The guidebook still lies there for anyone who wants it.
 */
@Mixin(SPDSettings.class)
abstract class IntroMixin {
	@Inject(method = "intro()Z", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$never(CallbackInfoReturnable<Boolean> cir) { cir.setReturnValue(false); }
}
