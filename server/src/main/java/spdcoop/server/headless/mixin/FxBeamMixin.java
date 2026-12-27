package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.watabou.utils.PointF;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Fx;
import spdcoop.server.headless.Stage;

/** The players' windows show it. See {@link spdcoop.server.Fx}. */
@Mixin(Beam.class)
abstract class FxBeamMixin {
	@Inject(method = "<init>(Lcom/watabou/utils/PointF;Lcom/watabou/utils/PointF;Lcom/shatteredpixel/shatteredpixeldungeon/effects/Effects$Type;F)V", at = @At("TAIL"))
	private void spdcoop$tell(PointF from, PointF to, Effects.Type look, float seconds, CallbackInfo ci) {
		Stage.between(Fx.BEAM, (Object) this instanceof Beam.SunRay ? -1 : look.ordinal(), from, to);
	}
}
