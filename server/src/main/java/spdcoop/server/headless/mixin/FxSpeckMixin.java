package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.watabou.noosa.particles.Emitter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.server.Fx;

/** Remembers which particles these are, so that the windows can be told. See {@link spdcoop.server.Fx}. */
@Mixin(Speck.class)
abstract class FxSpeckMixin {
	@Inject(method = "factory(IZ)Lcom/watabou/noosa/particles/Emitter$Factory;", at = @At("RETURN"))
	private static void spdcoop$know(int type, boolean light, CallbackInfoReturnable<Emitter.Factory> cir) { Fx.speck(cir.getReturnValue(), type, light); }
}
