package spdcoop.quickslots.mixin;

import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.watabou.input.GameAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.quickslots.QuickSlotLabels;
import spdcoop.quickslots.QuickSlotsMod;

/** Lets the slots beyond the game's six answer to a key of their own, and names themselves in the hover text. */
@Mixin(QuickSlotButton.class)
public abstract class QuickSlotButtonMixin {

	@Shadow private int slotNum;

	@Inject(method = "keyAction", at = @At("HEAD"), cancellable = true)
	private void spdcoop$extra(CallbackInfoReturnable<GameAction> ci) {
		if (slotNum >= 6 && QuickSlot.SIZE > 6) {
			GameAction action = QuickSlotsMod.action(slotNum);
			if (action != null) ci.setReturnValue(action);
		}
	}

	@Redirect(method = "hoverText",
			at = @At(value = "INVOKE",
					target = "Lcom/shatteredpixel/shatteredpixeldungeon/messages/Messages;get(Ljava/lang/Class;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
	private String spdcoop$label(Class<?> owner, String key, Object... args) {
		return QuickSlotLabels.get(owner, key, args);
	}
}