package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.effects.CircleArc;
import com.shatteredpixel.shatteredpixeldungeon.ui.BusyIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.RealTime;

/** No turn counter or spinner in the corner in real time: see {@link spdcoop.realtime.ui.TurnCircle}. */
@Mixin(StatusPane.class)
abstract class StatusPaneMixin {
	@Shadow private BusyIndicator busy;
	@Shadow private CircleArc counter;

	@Inject(method = "update", at = @At("TAIL"))
	private void spdcoop$hideCounter(CallbackInfo ci) {
		counter.visible = !RealTime.active();
		if (RealTime.active()) busy.visible = false;
	}
}
