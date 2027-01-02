package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GreaterHaste;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.LethalHaste;
import spdcoop.realtime.RealTime;

/** Goes by steps and by the seconds of {@link LethalHaste}, and not by turns as well. */
@Mixin(GreaterHaste.class)
abstract class GreaterHasteMixin implements LethalHaste.Steps {
	@Shadow private int left;

	@Override public int spdcoop$left() { return left; }
	@Override public void spdcoop$left(int left) { this.left = left; }

	@Inject(method = "set", at = @At("TAIL"))
	private void spdcoop$given(int time, CallbackInfo ci) { if (RealTime.active()) LethalHaste.given((GreaterHaste) (Object) this); }

	@WrapOperation(method = "act", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/buffs/GreaterHaste;spendMove()V"))
	private void spdcoop$turn(GreaterHaste self, Operation<Void> rules) { if (!RealTime.active()) rules.call(self); }
}
