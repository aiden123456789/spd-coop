package spdcoop.controller;

import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.input.ControllerHandler;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.utils.Signal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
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

	private static final Map<Window, WindowNav> ALL = new WeakHashMap<>();
	/** Which button the next window starts on, for one that replaces itself. */
	private static int start = -1;

	private final Window window;
	private final NavFrame frame;
	private Button current;

	public WindowNav(Window window) {
		this.window = window;
		frame = new NavFrame(window);
		ALL.put(window, this);
	}

	static void startOn(int button) { start = button; }

	/** Shows the frame in this window if it isn't there yet. */
	static void focus(Window w) {
		WindowNav n = ALL.get(w);
		if (n == null) return;
		List<Button> buttons = n.buttons();
		if (buttons.isEmpty() || n.current != null && buttons.contains(n.current)) return;
		n.current = buttons.get(start >= 0 && start < buttons.size() ? start : HighlightNav.nearestTopLeft(boxes(buttons)));
		start = -1;
		n.frame.show(n.current);
	}

	@Override
	public boolean onSignal(KeyEvent e) {
		if (!ControllerHandler.controllerActive || window.parent == null) return false;
		MenuNav.hideFrame(); // a window is open: the menu's frame must not peek out over it
		int dx = e.code == RIGHT ? 1 : e.code == LEFT ? -1 : 0;
		int dy = e.code == DOWN ? 1 : e.code == UP ? -1 : 0;
		boolean press = e.code == Input.Keys.BUTTON_A;
		if (dx == 0 && dy == 0 && !press) return false;
		List<Button> buttons = buttons();
		if (buttons.isEmpty()) return false;
		if (!e.pressed) return true; // the press already did the work
		if (press) {
			if (current == null || !buttons.contains(current)) { // nothing framed yet: show where the frame is
				current = buttons.get(HighlightNav.nearestTopLeft(boxes(buttons)));
				frame.show(current);
				return true;
			}
			((ButtonAccess) current).spdcoop$click();
			return true;
		}
		List<HighlightNav.Box> boxes = boxes(buttons);
		int prev = buttons.indexOf(current);
		if (prev < 0) prev = HighlightNav.nearestTopLeft(boxes); // first press moves from the start button
		int i = HighlightNav.next(boxes, prev, dx, dy);
		if (i >= 0) {
			current = buttons.get(i);
			frame.show(current);
		}
		return true;
	}

	static List<HighlightNav.Box> boxes(List<Button> buttons) {
		List<HighlightNav.Box> boxes = new ArrayList<>();
		for (Button b : buttons) boxes.add(new HighlightNav.Box(b.left(), b.top(), b.width(), b.height()));
		return boxes;
	}

	/** Buttons a player could click right now, in screen order. */
	List<Button> buttons() {
		return buttonsIn(window);
	}

	/** The buttons of a group tree, in screen order. */
	static List<Button> buttonsIn(Group group) {
		List<Button> out = new ArrayList<>();
		collect(group, out);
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

	/** The framed button, or null. For tests. */
	public Button current() { return current; }
}
