package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.controller.Pads;

/** Notes where the last shot went, to throw there again. */
@Mixin(CellSelector.class)
abstract class AimedMixin {
	@Inject(method = "select(II)V", at = @At("HEAD"))
	private void spdcoop$aimed(int cell, int button, CallbackInfo ci) { Pads.aimed(cell); }
}
