package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.base.ui.Rows;
import spdcoop.controller.PadSettingsUi;

/** Adds the controller's rows to Control Settings, after the base mod has put the game's in order. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings$InputTab")
abstract class SettingsInputMixin extends Component {
	@Shadow RenderedTextBlock title;
	@Shadow ColorBlock sep1;
	@Shadow RedButton btnKeyBindings;
	/** The original's list of controller buttons, which ours takes the place of. Null without a controller. */
	@Shadow RedButton btnControllerBindings;
	@Shadow OptionSlider optControlSens, optHoldMoveSens;
	@Unique private PadSettingsUi spdcoop$pad;

	@Inject(method = "createChildren", at = @At("TAIL"))
	private void spdcoop$padBuild(CallbackInfo ci) {
		spdcoop$pad = new PadSettingsUi(this);
		Rows.name(optControlSens, Rows.words("Controller Pointer Sensitivity", "Pointer Sensitivity"));
		if (btnControllerBindings != null) btnControllerBindings.visible = btnControllerBindings.active = false;
	}

	@Inject(method = "layout", at = @At("TAIL"))
	private void spdcoop$padLayout(CallbackInfo ci) {
		height = spdcoop$pad.layout(new Rows(width).title(title, sep1), btnKeyBindings, optHoldMoveSens, optControlSens);
	}
}
