package spdcoop.controller.mixin;

import com.badlogic.gdx.Input;
import com.watabou.input.KeyEvent;
import com.watabou.utils.Signal;
import java.util.ArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.api.HeroControl;
import spdcoop.api.HeroControls;

/**
 * The original turns right stick click (bound to LEFT_CLICK) into a tap at the controller pointer
 * and hides the key event, so controller code never sees the button. In real time that click is
 * the auto/manual switch instead, so take the event out of the queue before the original converts
 * it. Turn-based keeps the original's click-at-cursor behaviour.
 */
@Mixin(KeyEvent.class)
public abstract class KeyEventMixin {

	@Shadow private static ArrayList<KeyEvent> keyEvents;
	@Shadow private static Signal<KeyEvent> keySignal;

	@Unique
	private static boolean spdcoop$modeSwitch() {
		HeroControl control = HeroControls.get();
		return control != null && control.realTime();
	}

	@Inject(method = "processKeyEvents", at = @At("HEAD"))
	private static void spdcoop$divertStickClick(CallbackInfo ci) {
		if (!spdcoop$modeSwitch()) return;
		for (int i = keyEvents.size() - 1; i >= 0; i--) {
			KeyEvent k = keyEvents.get(i);
			if (k.code == Input.Keys.BUTTON_THUMBR) {
				keyEvents.remove(i);
				keySignal.dispatch(k);
			}
		}
	}
}