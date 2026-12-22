package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;

/** Class abilities would run rules in this window. */
@Mixin(ActionIndicator.class)
abstract class ActionIndicatorMixin {
	@Inject(method = "onClick", at = @At("HEAD"), cancellable = true)
	private void spdcoop$notYet(CallbackInfo ci) {
		if (!NetGame.active()) return;
		NetGame.notYet();
		ci.cancel();
	}
}
