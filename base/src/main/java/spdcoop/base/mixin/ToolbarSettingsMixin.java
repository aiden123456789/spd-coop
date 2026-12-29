package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The window with the settings of the toolbar, on small interfaces: without the switch for the side of the indicators, which is last. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings$UITab$3$1")
abstract class ToolbarSettingsMixin extends Window {
	@Shadow CheckBox chkFlipToolbar, chkFlipTags;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void spdcoop$without(CallbackInfo ci) {
		chkFlipTags.visible = chkFlipTags.active = false;
		resize(width, (int) chkFlipToolbar.bottom());
	}
}
