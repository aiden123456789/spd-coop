package spdcoop.controller.mixin;

import com.watabou.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.controller.GameKeys;

/** The game cannot take another key while it goes through those of this frame. */
@Mixin(KeyEvent.class)
abstract class KeysInTurnMixin {
	@Inject(method = "processKeyEvents", at = @At("HEAD"))
	private static void spdcoop$begin(CallbackInfo ci) { GameKeys.busy(true); }

	@Inject(method = "processKeyEvents", at = @At("RETURN"))
	private static void spdcoop$end(CallbackInfo ci) { GameKeys.busy(false); }
}
