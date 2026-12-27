package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Fx;
import spdcoop.server.headless.Stage;

/** A creature is thrown or pulled somewhere. The players' windows show it. See {@link spdcoop.server.Fx}. */
@Mixin(Pushing.class)
abstract class FxPushMixin {
	@Inject(method = "<init>(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;II)V", at = @At("TAIL"))
	private void spdcoop$tell(Char c, int from, int to, CallbackInfo ci) { Stage.fx(Fx.PUSH, c.id(), from, to); }
}
