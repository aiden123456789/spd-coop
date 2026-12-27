package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.effects.Identification;
import com.watabou.utils.PointF;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Fx;
import spdcoop.server.headless.Stage;

/** The players' windows show it. See {@link spdcoop.server.Fx}. */
@Mixin(Identification.class)
abstract class FxIdentifyMixin {
	@Inject(method = "<init>", at = @At("TAIL"))
	private void spdcoop$tell(PointF p, CallbackInfo ci) {
		int[] out = new int[Fx.PLACE];
		Fx.place(out, 0, p);
		Stage.fx(Fx.IDENTIFY, out);
	}
}
