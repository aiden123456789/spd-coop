package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.watabou.noosa.Group;
import com.watabou.noosa.Visual;
import com.watabou.utils.PointF;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.server.Fx;
import spdcoop.server.headless.Stage;

/** The players' windows show it. See {@link spdcoop.server.Fx}. */
@Mixin(Flare.class)
abstract class FxFlareMixin extends Visual {
	@Shadow private boolean lightMode;
	@Shadow private int nRays;
	@Unique private float spdcoop$wide;

	private FxFlareMixin() { super(0, 0, 0, 0); }

	@Inject(method = "<init>", at = @At("TAIL"))
	private void spdcoop$know(int rays, float radius, CallbackInfo ci) { spdcoop$wide = radius; }

	@Inject(method = "show(Lcom/watabou/noosa/Visual;F)Lcom/shatteredpixel/shatteredpixeldungeon/effects/Flare;", at = @At("HEAD"))
	private void spdcoop$tell(Visual over, float seconds, CallbackInfoReturnable<Flare> cir) { spdcoop$told(over.center(), seconds); }

	@Inject(method = "show(Lcom/watabou/noosa/Group;Lcom/watabou/utils/PointF;F)Lcom/shatteredpixel/shatteredpixeldungeon/effects/Flare;", at = @At("HEAD"))
	private void spdcoop$tell(Group parent, PointF at, float seconds, CallbackInfoReturnable<Flare> cir) { spdcoop$told(at, seconds); }

	@Unique
	private void spdcoop$told(PointF at, float seconds) {
		if (seconds <= 0) return; // for as long as something else says
		int[] out = new int[Fx.PLACE + 5];
		int i = Fx.place(out, 0, at);
		out[i++] = nRays;
		out[i++] = Math.round(spdcoop$wide);
		out[i++] = Math.round(rm * 255) << 16 | Math.round(gm * 255) << 8 | Math.round(bm * 255);
		out[i++] = lightMode ? 1 : 0;
		out[i] = Math.round(seconds * 1000);
		Stage.fx(Fx.FLARE, out);
	}
}
