package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.input.ControllerHandler;
import com.watabou.noosa.Group;
import spdcoop.controller.logic.PadAction;
import spdcoop.controller.sdl.PadDevice;

/** While a controller is in use: a picture of its inventory button on the one in the toolbar. */
public final class PadHints extends Group {
	private String made = "";
	private PadGlyph inventory;

	@Override
	public void update() {
		super.update();
		PadDevice d = ControllerHandler.controllerActive ? Pads.device() : null;
		visible = d != null && !GameScene.showingWindow();
		if (!visible) return;
		String input = Pads.input(PadAction.INVENTORY), now = d.profile() + Pads.family(d) + input;
		if (!now.equals(made)) {
			made = now;
			clear();
			inventory = PadGlyph.of(input, Pads.family(d), d.known());
			if (inventory != null) add(inventory);
		}
		if (inventory == null) return;
		inventory.visible = false;
		for (ToolRow.Tool t : ToolRow.shown()) {
			if (t.kind() != ToolRow.Kind.INVENTORY) continue;
			inventory.visible = true;
			inventory.x = t.button().left() + 1;
			inventory.y = t.button().bottom() - inventory.height() - 1;
			PixelScene.align(inventory);
		}
	}
}
