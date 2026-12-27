package spdcoop.server.headless.mixin;

import com.watabou.noosa.Visual;
import com.watabou.utils.PointF;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.server.headless.Stage;

/** Sprites have no place here, so that of their creature is asked for. */
@Mixin(Visual.class)
abstract class FxCenterMixin {
	@Inject(method = "center()Lcom/watabou/utils/PointF;", at = @At("RETURN"), cancellable = true)
	private void spdcoop$creature(CallbackInfoReturnable<PointF> cir) { cir.setReturnValue(Stage.center(this, cir.getReturnValue())); }
}
