package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.RealTime;

/** Picking something up takes no time. */
@Mixin(Item.class)
abstract class ItemMixin {
	@Inject(method = "pickupDelay", at = @At("HEAD"), cancellable = true)
	private void spdcoop$instant(CallbackInfoReturnable<Float> cir) {
		if (RealTime.active()) cir.setReturnValue(0f);
	}
}
