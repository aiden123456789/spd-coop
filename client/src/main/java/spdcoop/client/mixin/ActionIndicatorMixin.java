package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;
import spdcoop.net.Messages;
import spdcoop.realtime.Lock;

/** The class ability button. */
@Mixin(ActionIndicator.class)
abstract class ActionIndicatorMixin {
	@Inject(method = "onClick", at = @At("HEAD"), cancellable = true)
	private void spdcoop$ask(CallbackInfo ci) {
		if (!NetGame.active()) return;
		if (!Lock.give() && ActionIndicator.action != null) NetGame.order(Messages.Order.ABILITY, ActionIndicator.action.getClass().getName());
		ci.cancel();
	}
}
