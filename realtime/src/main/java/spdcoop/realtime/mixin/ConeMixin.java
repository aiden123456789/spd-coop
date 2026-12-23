package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Through;

/** A hero's cone of fire spares the other players. */
@Mixin(ConeAOE.class)
abstract class ConeMixin {
	@Inject(method = "<init>(Lcom/shatteredpixel/shatteredpixeldungeon/mechanics/Ballistica;FFI)V", at = @At("TAIL"))
	private void spdcoop$spare(Ballistica core, float maxDist, float degrees, int params, CallbackInfo ci) { Through.spare((ConeAOE) (Object) this, params); }
}
