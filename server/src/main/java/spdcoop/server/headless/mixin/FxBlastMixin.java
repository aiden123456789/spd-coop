package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Fx;
import spdcoop.server.headless.Stage;

/** The players' windows show it. See {@link spdcoop.server.Fx}. */
@Mixin(WandOfBlastWave.BlastWave.class)
abstract class FxBlastMixin {
	@Inject(method = "blast(IFI)V", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$tell(int cell, float radius, int color, CallbackInfo ci) {
		Stage.fx(Fx.BLAST, cell, Float.floatToIntBits(radius), color);
		ci.cancel();
	}
}
