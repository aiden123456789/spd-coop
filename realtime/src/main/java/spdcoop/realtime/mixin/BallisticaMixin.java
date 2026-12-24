package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Through;

/** Shots pass the other players. The second look for a creature is the one that stops a shot; the first is about walls. */
@Mixin(Ballistica.class)
abstract class BallisticaMixin {
	@ModifyExpressionValue(method = "build", at = @At(value = "INVOKE", ordinal = 1, target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;findChar(I)Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;"))
	private Char spdcoop$pass(Char met, int from, int to, boolean stopTarget, boolean stopChars, boolean stopTerrain, boolean ignoreSoftSolid) {
		return Through.passes(met, from, to) ? null : met;
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void spdcoop$land(int from, int to, int params, CallbackInfo ci) { Through.land((Ballistica) (Object) this); }
}
