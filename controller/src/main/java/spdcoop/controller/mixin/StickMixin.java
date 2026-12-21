package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.watabou.input.GameAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.controller.PadSettings;
import spdcoop.controller.logic.StickMath;

/** Left stick walking: adjustable dead zone, 8 directions with a little overlap so it does not flicker. */
@Mixin(CellSelector.class)
abstract class StickMixin {
	private static final GameAction[] DIRS = {SPDAction.N, SPDAction.NE, SPDAction.E, SPDAction.SE,
			SPDAction.S, SPDAction.SW, SPDAction.W, SPDAction.NW};

	@Shadow private GameAction leftStickAction;

	@Inject(method = "actionFromStick", at = @At("HEAD"), cancellable = true)
	private void spdcoop$snap(float x, float y, CallbackInfoReturnable<GameAction> cir) {
		int previous = -1;
		for (int i = 0; i < DIRS.length; i++) if (DIRS[i] == leftStickAction) previous = i;
		int d = StickMath.direction(x, y, PadSettings.deadZone(), previous);
		cir.setReturnValue(d < 0 ? SPDAction.NONE : DIRS[d]);
	}
}
