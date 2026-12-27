package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.Surprise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Fx;
import spdcoop.server.headless.Stage;

/** The players' windows show it. See {@link spdcoop.server.Fx}. */
@Mixin(Surprise.class)
abstract class FxSurpriseMixin {
	@Inject(method = "hit(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;F)V", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$tell(Char c, float angle, CallbackInfo ci) {
		Stage.fx(Fx.SURPRISE, c.id(), c.pos, Float.floatToIntBits(angle));
		ci.cancel();
	}

	@Inject(method = "hit(IF)V", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$tell(int cell, float angle, CallbackInfo ci) {
		Stage.fx(Fx.SURPRISE, 0, cell, Float.floatToIntBits(angle));
		ci.cancel();
	}
}
