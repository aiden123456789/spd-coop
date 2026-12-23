package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.DeviceCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.base.ui.Rows;

/** Sliders first, then the boxes. Vibration is only there for a device that shakes by itself; a controller has its own switch. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings$UITab", priority = 900)
abstract class UiTabMixin extends Component {
	@Shadow RenderedTextBlock title;
	@Shadow ColorBlock sep1, sep2;
	@Shadow OptionSlider optUIMode, optUIScale;
	@Shadow RedButton btnToolbarSettings;
	@Shadow CheckBox chkFlipTags, chkFont, chkVibrate;

	@Inject(method = "createChildren", at = @At("TAIL"))
	private void spdcoop$names(CallbackInfo ci) {
		Rows.small(optUIMode, optUIScale);
		sep2.visible = false;
		if (DeviceCompat.isDesktop()) chkVibrate.visible = chkVibrate.active = false;
	}

	@Inject(method = "layout", at = @At("TAIL"))
	private void spdcoop$rows(CallbackInfo ci) {
		height = new Rows(width).title(title, sep1).row(optUIMode, optUIScale).row(btnToolbarSettings)
				.row(chkFlipTags, chkFont).row(chkVibrate.visible ? chkVibrate : null).bottom();
	}
}
