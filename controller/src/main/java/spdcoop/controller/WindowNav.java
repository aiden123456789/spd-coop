package spdcoop.controller;

import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.input.ControllerHandler;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.utils.Signal;
import java.util.ArrayList;
import java.util.List;
import spdcoop.controller.logic.HighlightNav;
import spdcoop.controller.mixin.ButtonAccess;
import spdcoop.controller.mixin.GroupAccess;

/**
 * Highlight movement in a window: the D-pad moves a frame between the window's buttons and A
 * presses the framed one. Only for controller players; the cursor keeps working alongside.
 */
public final class WindowNav implements Signal.Listener<KeyEvent> {
	static final int UP = Input.Keys.DPAD_UP + ControllerHandler.DPAD_KEY_OFFSET;
	static final int DOWN = Input.Keys.DPAD_DOWN + ControllerHandler.DPAD_KEY_OFFSET;
	static final int LEFT = Input.Keys.DPAD_LEFT + ControllerHandler.DPAD_KEY_OFFSET;
	static final int RIGHT = Input.Keys.DPAD_RIGHT + ControllerHandler.DPAD_KEY_OFFSET;
	private static final int COLOUR = 0xFFFFDD44;

	private final Window window;
	private Button current;
	private final ColorBlock[] frame = new ColorBlock[4];

	public WindowNav(Window window) { this.window = window; }

	@Override
	public boolean onSignal(KeyEvent e) {
		if (!ControllerHandler.controllerActive || window.parent == null) return false;
		int dx = e.code == RIGHT ? 1 : e.code == LEFT ? -1 : 0;
		int dy = e.code == DOWN ? 1 : e.code == UP ? -1 : 0;
		boolean press = e.code == Input.Keys.BUTTON_A;
		if (dx == 0 && dy == 0 && !press) return false;
		List<Button> buttons = buttons();
		if (buttons.isEmpty()) return false;
		if (!e.pressed) return true; // the press already did the work
		if (press) {
			if (current == null || !buttons.contains(current)) return false; // nothing framed: let the window handle A
			((ButtonAccess) current).spdcoop$click();
			return true;
		}
		List<HighlightNav.Box> boxes = new ArrayList<>();
		for (Button b : buttons) boxes.add(new HighlightNav.Box(b.left(), b.top(), b.width(), b.height()));
		int i = HighlightNav.next(boxes, buttons.indexOf(current), dx, dy);
		if (i >= 0) {
			current = buttons.get(i);
			drawFrame();
		}
		return true;
	}

	/** Buttons a player could click right now, in screen order. */
	List<Button> buttons() {
		List<Button> out = new ArrayList<>();
		collect(window, out);
		return out;
	}

	private static void collect(Group g, List<Button> out) {
		ArrayList<Gizmo> members = ((GroupAccess) g).spdcoop$members();
		if (members == null) return;
		for (Gizmo m : new ArrayList<>(members)) {
			if (m == null || !m.visible || !m.active) continue;
			if (m instanceof Button b) {
				if (b.width() > 0 && b.height() > 0) out.add(b);
				continue; // a button's own children are its picture and label
			}
			if (m instanceof Group child) collect(child, out);
		}
	}

	private void drawFrame() {
		for (int i = 0; i < 4; i++) {
			if (frame[i] == null || frame[i].parent == null) {
				frame[i] = new ColorBlock(1, 1, COLOUR);
				window.add(frame[i]);
			} else {
				window.bringToFront(frame[i]);
			}
		}
		float x = current.left() - 1, y = current.top() - 1, w = current.width() + 2, h = current.height() + 2;
		place(frame[0], x, y, w, 1);
		place(frame[1], x, y + h - 1, w, 1);
		place(frame[2], x, y, 1, h);
		place(frame[3], x + w - 1, y, 1, h);
	}

	private static void place(ColorBlock b, float x, float y, float w, float h) {
		b.x = x;
		b.y = y;
		b.size(w, h);
	}

	/** The framed button, or null. For tests. */
	public Button current() { return current; }
}
