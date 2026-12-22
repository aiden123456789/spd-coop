package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.controller.PadSettingsUi;

/** Adds the controller's buttons, dead zone and vibration to the settings Input tab. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings$InputTab")
public abstract class SettingsInputMixin {
	/** The original's list of controller buttons, which ours takes the place of. Null without a controller. */
	@Shadow RedButton btnControllerBindings;

	@Inject(method = "createChildren", at = @At("TAIL"))
	private void spdcoop$padBuild(CallbackInfo ci) {
		PadSettingsUi.build((Object) this, btnControllerBindings);
	}

	@Inject(method = "layout", at = @At("TAIL"))
	private void spdcoop$padLayout(CallbackInfo ci) {
		PadSettingsUi.layout((Object) this, btnControllerBindings);
	}
}