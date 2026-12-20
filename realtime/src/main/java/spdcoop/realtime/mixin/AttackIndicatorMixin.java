package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Combat;

/** Holding the attack button keeps swinging in Manual mode. */
@Mixin(AttackIndicator.class)
abstract class AttackIndicatorMixin {
	@Inject(method = "onPointerDown", at = @At("HEAD"))
	private void spdcoop$down(CallbackInfo ci) { Combat.held = true; }

	@Inject(method = "onPointerUp", at = @At("HEAD"))
	private void spdcoop$up(CallbackInfo ci) { Combat.held = false; }
}
