package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.input.ControllerHandler;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.noosa.ui.Component;
import java.util.List;

/**
 * Shows where the controller is in the open inventory or on the row of quickslots: a line round the part
 * it is in, and corners round the slot. All of it lies in the gaps, so that no item, number or level is covered.
 */
public final class PaneFrame extends Group {
	private static final int PART = 0xFFB08D3C, CORNER = 0xFFFFFFFF;
	private static final float ARM = 4;
	private static boolean showing;

	/** The four sides of the part, then two for each corner of the slot. */
	private final ColorBlock[] sides = new ColorBlock[4], corners = new ColorBlock[8];

	public PaneFrame() {
		for (int i = 0; i < sides.length; i++) add(sides[i] = new ColorBlock(1, 1, PART));
		for (int i = 0; i < corners.length; i++) add(corners[i] = new ColorBlock(1, 1, CORNER));
		visible = false;
	}

	/** The corners stand for the cursor now, so that is not drawn. */
	public static boolean hidesCursor() { return showing; }

	@Override
	public void update() {
		super.update();
		Component at = ControllerHandler.controllerActive && PadCursor.shown() && !GameScene.showingWindow() ? Pads.driver().marked() : null;
		visible = showing = at != null;
		if (!visible) return;
		List<? extends Component> part = Pads.driver().markedPart();
		for (ColorBlock b : sides) b.visible = !part.isEmpty();
		if (!part.isEmpty()) {
			float l = Float.MAX_VALUE, t = l, r = -l, b = -l;
			for (Component c : part) {
				l = Math.min(l, c.left());
				t = Math.min(t, c.top());
				r = Math.max(r, c.right());
				b = Math.max(b, c.bottom());
			}
			put(sides[0], l - 1, t - 1, r - l + 2, 1);
			put(sides[1], l - 1, b, r - l + 2, 1);
			put(sides[2], l - 1, t - 1, 1, b - t + 2);
			put(sides[3], r, t - 1, 1, b - t + 2);
		}
		float l = at.left() - 1, t = at.top() - 1, r = at.right(), b = at.bottom();
		for (int i = 0; i < 4; i++) {
			boolean right = i % 2 == 1, low = i > 1;
			put(corners[2 * i], right ? r + 1 - ARM : l, low ? b : t, ARM, 1);
			put(corners[2 * i + 1], right ? r : l, low ? b + 1 - ARM : t, 1, ARM);
		}
	}

	private static void put(ColorBlock b, float x, float y, float w, float h) {
		b.x = x;
		b.y = y;
		b.size(w, h);
	}

	@Override
	public void destroy() {
		super.destroy();
		showing = false;
	}
}
