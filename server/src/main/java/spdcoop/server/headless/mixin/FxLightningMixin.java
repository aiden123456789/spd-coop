package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.watabou.utils.Callback;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Fx;
import spdcoop.server.headless.Stage;

/** The players' windows show it. See {@link spdcoop.server.Fx}. */
@Mixin(Lightning.class)
abstract class FxLightningMixin {
	@Inject(method = "<init>(Ljava/util/List;Lcom/watabou/utils/Callback;)V", at = @At("TAIL"))
	private void spdcoop$tell(List<Lightning.Arc> arcs, Callback done, CallbackInfo ci) {
		int[] out = new int[arcs.size() * 2 * Fx.PLACE];
		int i = 0;
		for (Lightning.Arc a : arcs) i = Fx.place(out, Fx.place(out, i, ((FxArcAccess) a).spdcoop$start()), ((FxArcAccess) a).spdcoop$end());
		Stage.fx(Fx.LIGHTNING, out);
	}
}
