package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Lock;
import spdcoop.realtime.RealTime;

/** The button that began a blessing also gives it, as a quickslot does with a wand. In a network game the client looks after this button. */
@Mixin(ActionIndicator.class)
abstract class AbilityTagMixin {
	@Inject(method = "onClick", at = @At("HEAD"), cancellable = true)
	private void spdcoop$give(CallbackInfo ci) { if (RealTime.replica == null && Lock.give()) ci.cancel(); }
}
