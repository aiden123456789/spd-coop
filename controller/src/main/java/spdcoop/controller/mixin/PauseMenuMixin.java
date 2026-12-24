package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndGame;
import com.watabou.noosa.Game;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.api.Controls;
import spdcoop.controller.Pads;
import spdcoop.controller.WndPadLayout;

/** With modern controls the pause menu shows the controller too. With classic ones the menu is as it was. */
@Mixin(WndGame.class)
abstract class PauseMenuMixin extends Window {
	@Shadow private int pos;

	@Shadow private void addButton(RedButton button) {}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void spdcoop$controls(CallbackInfo ci) {
		if (!Controls.modern || Pads.device() == null) return;
		addButton(new RedButton("Controls") {
			@Override protected void onClick() {
				hide();
				Game.scene().addToFront(new WndPadLayout());
			}
		});
		resize(width, pos);
	}
}
