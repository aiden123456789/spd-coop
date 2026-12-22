package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventoryPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventorySlot;
import com.watabou.input.ControllerHandler;
import com.watabou.noosa.Group;
import spdcoop.controller.logic.PadAction;
import spdcoop.controller.mixin.InventoryPaneAccess;
import spdcoop.controller.sdl.PadDevice;

/** While a controller is in use: pictures of its buttons on the toolbar, and on the inventory pane. */
public final class PadHints extends Group {
	private String made = "";
	private PadGlyph inventory, swap;

	@Override
	public void update() {
		super.update();
		PadDevice d = ControllerHandler.controllerActive ? Pads.device() : null;
		visible = d != null && !GameScene.showingWindow();
		if (!visible) return;
		String input = Pads.input(PadAction.INVENTORY), swapIn = Pads.input(PadAction.QUICKSWAP),
				now = d.profile() + Pads.family(d) + input + swapIn;
		if (!now.equals(made)) {
			made = now;
			clear();
			inventory = PadGlyph.of(input, Pads.family(d), d.known());
			if (inventory != null) add(inventory);
			swap = PadGlyph.of(swapIn, Pads.family(d), d.known());
			if (swap != null) add(swap);
		}
		if (inventory != null) {
			inventory.visible = false;
			for (ToolRow.Tool t : ToolRow.shown()) {
				if (t.kind() != ToolRow.Kind.INVENTORY) continue;
				inventory.visible = true;
				inventory.x = t.button().left() + 1;
				inventory.y = t.button().bottom() - inventory.height() - 1;
				PixelScene.align(inventory);
			}
		}
		if (swap != null) swap.visible = place(swap);
	}

	/** Over the slot in the open inventory pane that the cursor is on, if there is one. */
	private static boolean place(PadGlyph swap) {
		InventoryPane pane = InventoryPaneAccess.spdcoop$instance();
		if (pane == null || !pane.isVisible() || !PadCursor.shown()) return false;
		for (Button b : WindowNav.buttonsIn(pane)) {
			if (!(b instanceof InventorySlot slot) || slot.item() == null || !PadCursor.over(b)) continue;
			swap.x = b.left() + 1;
			swap.y = b.bottom() - swap.height() - 1;
			PixelScene.align(swap);
			return true;
		}
		return false;
	}
}