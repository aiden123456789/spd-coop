package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.split.Splitscreen;

/** There is one window for all players on this computer, and the first of them has it. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings$DisplayTab")
abstract class SplitDisplayTabMixin {
	@Shadow CheckBox chkFullscreen;

	@Inject(method = "createChildren", at = @At("TAIL"))
	private void spdcoop$firstPlayers(CallbackInfo ci) {
		if (!Splitscreen.guest()) return;
		chkFullscreen.text("Fullscreen: Player 1");
		chkFullscreen.enable(false);
	}
}
