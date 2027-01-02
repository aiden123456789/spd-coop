package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.TargetHealthIndicator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Sentinel;

/** What cannot be hurt has no health bar over it. */
@Mixin(TargetHealthIndicator.class)
abstract class NoBarMixin {
	@Shadow private Char target;

	@Inject(method = "update", at = @At("HEAD"))
	private void spdcoop$none(CallbackInfo ci) { if (target != null && Sentinel.unbreakable(target)) target = null; }
}
