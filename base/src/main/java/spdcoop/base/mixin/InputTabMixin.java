package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.base.ui.Rows;

/** Control Settings: keys and controllers. The controller mod adds its own rows after this. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings$InputTab", priority = 900)
abstract class InputTabMixin extends Component {
	@Shadow RenderedTextBlock title;
	@Shadow ColorBlock sep1, sep2;
	@Shadow RedButton btnKeyBindings, btnControllerBindings;
	@Shadow OptionSlider optControlSens, optHoldMoveSens;

	@Inject(method = "createChildren", at = @At("TAIL"))
	private void spdcoop$names(CallbackInfo ci) {
		title.text(Rows.words(title.text(), "Control Settings"));
		Rows.small(optControlSens, optHoldMoveSens);
		sep2.visible = false;
	}

	@Inject(method = "layout", at = @At("TAIL"))
	private void spdcoop$rows(CallbackInfo ci) {
		height = new Rows(width).title(title, sep1).row(btnKeyBindings, btnControllerBindings).row(optHoldMoveSens, optControlSens).bottom();
	}
}
