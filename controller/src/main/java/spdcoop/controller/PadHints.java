package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.input.ControllerHandler;
import com.watabou.noosa.Group;
import spdcoop.controller.logic.PadAction;
import spdcoop.controller.sdl.PadDevice;

/**
 * While a controller is in use: pictures of its buttons on the toolbar. Search, wait and inventory show
 * the button that does the same.
 */
public final class PadHints extends Group {
	private String made = "";
	private PadGlyph search, wait, inventory;

	@Override
	public void update() {
		super.update();
		PadDevice d = ControllerHandler.controllerActive ? Pads.device() : null;
		visible = d != null && !GameScene.showingWindow();
		if (!visible) return;
		String now = d.profile() + Pads.family(d) + input(PadAction.EXAMINE) + "," + input(PadAction.WAIT) + "," + input(PadAction.INVENTORY);
		if (!now.equals(made)) {
			made = now;
			clear();
			search = make(d, PadAction.EXAMINE);
			wait = make(d, PadAction.WAIT);
			inventory = make(d, PadAction.INVENTORY);
		}
		for (PadGlyph g : new PadGlyph[] {search, wait, inventory}) if (g != null) g.visible = false;
		for (ToolRow.Tool t : ToolRow.shown()) {
			PadGlyph g = switch (t.kind()) {
				case SEARCH -> search;
				case WAIT -> wait;
				case INVENTORY -> inventory;
				case SLOT -> null;
			};
			if (g != null) place(g, t.button().left() + 1, t.button().bottom() - g.height() - 1);
		}
	}

	private static String input(PadAction a) { return Pads.input(a); }

	private PadGlyph make(PadDevice d, PadAction a) {
		PadGlyph g = PadGlyph.of(input(a), Pads.family(d), d.known());
		if (g != null) add(g);
		return g;
	}

	private static void place(PadGlyph g, float x, float y) {
		g.visible = true;
		g.x = x;
		g.y = y;
		PixelScene.align(g);
	}
}
