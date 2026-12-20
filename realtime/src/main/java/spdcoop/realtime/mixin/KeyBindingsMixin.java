package spdcoop.realtime.mixin;

import com.badlogic.gdx.Input;
import com.watabou.input.KeyBindings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The original only passes on keys bound to one of its actions; let the attack-mode key through too. */
@Mixin(KeyBindings.class)
abstract class KeyBindingsMixin {
	@Inject(method = "isKeyBound", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$modeKey(int keyCode, CallbackInfoReturnable<Boolean> cir) {
		if (keyCode == Input.Keys.F6) cir.setReturnValue(true);
	}
}
