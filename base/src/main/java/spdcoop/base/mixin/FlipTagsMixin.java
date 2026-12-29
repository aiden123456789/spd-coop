package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The indicators stay on their usual side. The settings have no switch for it any more, so an old choice does not count. */
@Mixin(SPDSettings.class)
abstract class FlipTagsMixin {
	@Inject(method = "flipTags()Z", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$never(CallbackInfoReturnable<Boolean> cir) { cir.setReturnValue(false); }
}
