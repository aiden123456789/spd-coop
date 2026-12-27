package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.watabou.noosa.Visual;
import com.watabou.utils.PointF;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Fx;
import spdcoop.server.headless.Stage;

/** The players' windows show it. See {@link spdcoop.server.Fx}. */
@Mixin(Splash.class)
abstract class FxSplashMixin {
	@Unique private static final float UP = -(float) Math.PI / 2, HALF = (float) Math.PI;

	@Inject(method = "at(Lcom/watabou/utils/PointF;II)V", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$tell(PointF p, int color, int n, CallbackInfo ci) {
		Stage.splash(p, 0, 0, UP, HALF, color, n, 0);
		ci.cancel();
	}

	@Inject(method = "at(Lcom/watabou/utils/PointF;FFII)V", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$tell(PointF p, float dir, float cone, int color, int n, CallbackInfo ci) {
		Stage.splash(p, 0, 0, dir, cone, color, n, 0);
		ci.cancel();
	}

	@Inject(method = "at(Lcom/watabou/utils/PointF;FFIIF)V", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$tell(PointF p, float dir, float cone, int color, int n, float interval, CallbackInfo ci) {
		Stage.splash(p, 0, 0, dir, cone, color, n, interval);
		ci.cancel();
	}

	/** All over something. Only creatures ask for it, and they are about as large as a cell. */
	@Inject(method = "around(Lcom/watabou/noosa/Visual;II)V", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$tell(Visual v, int color, int n, CallbackInfo ci) {
		Stage.splash(v.center(), Fx.CELL, Fx.CELL, UP, HALF, color, n, 0);
		ci.cancel();
	}
}
