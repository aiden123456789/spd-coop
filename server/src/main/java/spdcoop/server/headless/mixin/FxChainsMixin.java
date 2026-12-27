package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Fx;
import spdcoop.server.headless.Stage;

/** The players' windows show it. See {@link spdcoop.server.Fx}. */
@Mixin(Chains.class)
abstract class FxChainsMixin {
	@Inject(method = "<init>(Lcom/watabou/utils/PointF;Lcom/watabou/utils/PointF;Lcom/shatteredpixel/shatteredpixeldungeon/effects/Effects$Type;Lcom/watabou/utils/Callback;)V", at = @At("TAIL"))
	private void spdcoop$tell(PointF from, PointF to, Effects.Type look, Callback done, CallbackInfo ci) { Stage.between(Fx.CHAINS, look.ordinal(), from, to); }
}
