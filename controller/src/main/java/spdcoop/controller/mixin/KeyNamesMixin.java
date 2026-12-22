package spdcoop.controller.mixin;

import com.watabou.input.GameAction;
import com.watabou.input.KeyBindings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.controller.Pads;

/** Where the game names a controller button, in a tooltip or a hint, it names the one from our button map. */
@Mixin(KeyBindings.class)
abstract class KeyNamesMixin {
	@Inject(method = "getFirstKeyForAction", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$key(GameAction action, boolean preferController, CallbackInfoReturnable<Integer> cir) {
		if (preferController && Pads.device() != null) cir.setReturnValue(Pads.keyFor(action));
	}

	@Inject(method = "getKeyName", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$name(int keyCode, CallbackInfoReturnable<String> cir) {
		String name = Pads.nameOf(keyCode);
		if (name != null) cir.setReturnValue(name);
	}
}
