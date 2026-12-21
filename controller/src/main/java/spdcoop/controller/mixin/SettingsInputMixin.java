package spdcoop.controller.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.controller.PadSettingsUi;

/** Adds the dead zone and vibration rows to the settings Input tab. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings$InputTab")
public abstract class SettingsInputMixin {
	@Inject(method = "createChildren", at = @At("TAIL"))
	private void spdcoop$padBuild(CallbackInfo ci) {
		PadSettingsUi.build((Object) this);
	}

	@Inject(method = "layout", at = @At("TAIL"))
	private void spdcoop$padLayout(CallbackInfo ci) {
		PadSettingsUi.layout((Object) this);
	}
}