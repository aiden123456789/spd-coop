package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.base.ui.Rows;

/** Sliders first, then the boxes, with small names on every slider. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings$DisplayTab", priority = 900)
abstract class DisplayTabMixin extends Component {
	@Shadow RenderedTextBlock title;
	@Shadow ColorBlock sep1, sep2;
	@Shadow CheckBox chkFullscreen, chkLandscape;
	@Shadow OptionSlider optBrightness, optVisGrid, optFollowIntensity, optScreenShake;

	@Inject(method = "createChildren", at = @At("TAIL"))
	private void spdcoop$names(CallbackInfo ci) {
		Rows.small(optBrightness, optVisGrid, optFollowIntensity, optScreenShake);
		sep2.visible = false;
	}

	@Inject(method = "layout", at = @At("TAIL"))
	private void spdcoop$rows(CallbackInfo ci) {
		height = new Rows(width).title(title, sep1).row(optBrightness, optVisGrid).row(optFollowIntensity, optScreenShake)
				.row(chkFullscreen, chkLandscape).bottom();
	}
}
