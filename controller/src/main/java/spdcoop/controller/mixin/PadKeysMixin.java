package spdcoop.controller.mixin;

import com.badlogic.gdx.Input;
import com.watabou.input.ControllerHandler;
import com.watabou.input.InputHandler;
import com.watabou.input.KeyEvent;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Developer testing without a controller: with the environment variable SPDCOOP_KEYS_AS_PAD=1,
 * some keyboard keys act as controller buttons. I/J/K/L = D-pad, U = A, O = B, 7/8/9/0 = X/Y/L1/R1,
 * P = right stick click. Off for players unless they set the variable.
 */
@Mixin(InputHandler.class)
abstract class PadKeysMixin {
	@Unique private static final boolean ON = "1".equals(System.getenv("SPDCOOP_KEYS_AS_PAD"));
	@Unique private static final int D = ControllerHandler.DPAD_KEY_OFFSET;
	@Unique private static final Map<Integer, Integer> KEYS = Map.of(
			Input.Keys.I, Input.Keys.DPAD_UP + D, Input.Keys.K, Input.Keys.DPAD_DOWN + D,
			Input.Keys.J, Input.Keys.DPAD_LEFT + D, Input.Keys.L, Input.Keys.DPAD_RIGHT + D,
			Input.Keys.U, Input.Keys.BUTTON_A, Input.Keys.O, Input.Keys.BUTTON_B,
			Input.Keys.NUM_7, Input.Keys.BUTTON_X, Input.Keys.NUM_8, Input.Keys.BUTTON_Y,
			Input.Keys.NUM_9, Input.Keys.BUTTON_L1, Input.Keys.NUM_0, Input.Keys.BUTTON_R1);

	@Inject(method = "keyDown", at = @At("HEAD"), cancellable = true)
	private void spdcoop$down(int keyCode, CallbackInfoReturnable<Boolean> cir) { spdcoop$send(keyCode, true, cir); }

	@Inject(method = "keyUp", at = @At("HEAD"), cancellable = true)
	private void spdcoop$up(int keyCode, CallbackInfoReturnable<Boolean> cir) { spdcoop$send(keyCode, false, cir); }

	@Unique
	private static void spdcoop$send(int keyCode, boolean pressed, CallbackInfoReturnable<Boolean> cir) {
		if (!ON) return;
		Integer pad = keyCode == Input.Keys.P ? Integer.valueOf(Input.Keys.BUTTON_THUMBR) : KEYS.get(keyCode);
		if (pad == null) return;
		ControllerHandler.controllerActive = true;
		KeyEvent.addKeyEvent(new KeyEvent(pad, pressed));
		cir.setReturnValue(true);
	}
}
