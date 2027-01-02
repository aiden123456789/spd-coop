package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndGame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;
import spdcoop.net.Messages;
import spdcoop.server.DebugRoom;

/** In a debug room the game's menu also has the debug menu, and a button that makes the room new. */
@Mixin(WndGame.class)
abstract class DebugMenuMixin extends Window {
	@Shadow private int pos;
	@Shadow private void addButton(RedButton button) {}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void spdcoop$debug(CallbackInfo ci) {
		if (!NetGame.debugging()) return;
		addButton(spdcoop$button("Debug Menu", DebugRoom.MENU));
		addButton(spdcoop$button("Reset Room", DebugRoom.RESET));
		resize(width, pos);
	}

	private RedButton spdcoop$button(String label, String what) {
		return new RedButton(label) {
			@Override protected void onClick() {
				hide();
				NetGame.freshMenu();
				NetGame.order(Messages.Order.DEBUG, what);
			}
		};
	}
}
