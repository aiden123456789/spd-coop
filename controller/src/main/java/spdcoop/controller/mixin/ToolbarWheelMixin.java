package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.watabou.noosa.ui.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.controller.WheelTile;

/** The wheel's button in place of the quickslots, when the player has chosen that. */
@Mixin(Toolbar.class)
abstract class ToolbarWheelMixin extends Component {
	@Unique private WheelTile spdcoop$wheel;

	@Inject(method = "createChildren", at = @At("TAIL"))
	private void spdcoop$add(CallbackInfo ci) { add(spdcoop$wheel = new WheelTile()); }

	@Inject(method = "layout", at = @At("RETURN"))
	private void spdcoop$place(CallbackInfo ci) { spdcoop$wheel.place((Toolbar) (Object) this); }

	@Inject(method = "alpha", at = @At("TAIL"))
	private void spdcoop$fade(float value, CallbackInfo ci) { spdcoop$wheel.alpha(value); }
}
