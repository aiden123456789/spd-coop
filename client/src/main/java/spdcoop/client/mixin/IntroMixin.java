package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.client.NetGame;

/** The tutorial hides the screen's controls until the first solo steps are done; not here. */
@Mixin(SPDSettings.class)
abstract class IntroMixin {
	@Inject(method = "intro()Z", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$noTutorial(CallbackInfoReturnable<Boolean> ci) {
		if (NetGame.active()) ci.setReturnValue(false);
	}
}
