package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;

/** A held key or stick asks for one step at a time. */
@Mixin(CellSelector.class)
abstract class CellSelectorMixin {
	@Inject(method = "processKeyHold", at = @At("HEAD"), cancellable = true)
	private void spdcoop$oneStep(CallbackInfo ci) {
		if (NetGame.stepping()) ci.cancel();
	}
}
