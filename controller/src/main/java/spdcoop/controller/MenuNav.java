package spdcoop.controller;

import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.StartScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.input.ControllerHandler;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.utils.Signal;
import java.util.ArrayList;
import java.util.List;
import spdcoop.controller.logic.HighlightNav;
import spdcoop.controller.mixin.ButtonAccess;
import spdcoop.controller.mixin.GroupAccess;

/**
 * Highlight movement on the menu scenes (title, hero select, start): the direction pad moves a frame
 * between the scene's buttons and A presses the framed one. Windows take priority: while one is
 * open over a menu scene, {@link WindowNav} has the pad and the scene stays quiet.
 */
public final class MenuNav implements Signal.Listener<KeyEvent> {
	private static MenuNav instance;

	private Group scene;
	private Button current;
	private NavFrame frame;

	/** Registers the one listener; called when a menu scene is created. */
	public static void attach() {
		if (instance == null) {
			instance = new MenuNav();
			KeyEvent.addKeyListener(instance);
		}
	}

	@Override
	public boolean onSignal(KeyEvent e) {
		if (!ControllerHandler.controllerActive) return false;
		Group s = com.watabou.noosa.Game.scene();
		if (!(s instanceof TitleScene) && !(s instanceof HeroSelectScene)
				&& !(s instanceof StartScene)) return false;
		if (hasWindow(s)) {
			hideFrame();
			return false;
		}
		int dx = e.code == WindowNav.RIGHT ? 1 : e.code == WindowNav.LEFT ? -1 : 0;
		int dy = e.code == WindowNav.DOWN ? 1 : e.code == WindowNav.UP ? -1 : 0;
		boolean press = e.code == Input.Keys.BUTTON_A;
		if (dx == 0 && dy == 0 && !press) return false;
		List<Button> buttons = WindowNav.buttonsIn(s);
		if (buttons.isEmpty()) return false;
		if (!e.pressed) return true; // the press already did the work
		if (press) {
			if (current == null || !buttons.contains(current)) return false; // nothing framed: let the scene handle A
			frame.show(current);
			((ButtonAccess) current).spdcoop$click();
			if (hasWindow(s)) frame.hide(); // the press opened a window: the frame must not peek over it
			return true;
		}
		if (frame == null || frame.group() != s) {
			frame = new NavFrame(s);
			current = null;
		}
		List<Button> menu = menuButtons(buttons);
		List<HighlightNav.Box> boxes = new ArrayList<>();
		for (Button b : menu) boxes.add(new HighlightNav.Box(b.left(), b.top(), b.width(), b.height()));
		int prev = menu.indexOf(current);
		if (prev < 0) prev = HighlightNav.nearestTopLeft(boxes); // first press moves from the start button
		int i = HighlightNav.next(boxes, prev, dx, dy);
		if (i >= 0) {
			current = menu.get(i);
			frame.show(current);
		}
		return true;
	}

	/**
	 * The scene's menu buttons without the icon-only ones (title exit, scroll chevron):
	 * those are ~20 px wide, menu buttons are 77 px and up, and a frame around an icon
	 * reads as noise. Mouse and touch can still reach the icons.
	 */
	private static List<Button> menuButtons(List<Button> buttons) {
		List<Button> menu = new ArrayList<>();
		for (Button b : buttons) {
			if (b.width() >= 40) menu.add(b);
		}
		return menu.isEmpty() ? buttons : menu;
	}

	/** Hides the menu frame; {@link WindowNav} calls this so a leftover frame never peeks out over an open window. */
	static void hideFrame() {
		if (instance != null && instance.frame != null) instance.frame.hide();
	}

	/** True while a window sits over the scene, so WindowNav gets the pad first. */
	private static boolean hasWindow(Group g) {
		return hasWindow(g, 0);
	}

	private static boolean hasWindow(Group g, int depth) {
		if (depth > 2) return false;
		ArrayList<Gizmo> members = ((GroupAccess) g).spdcoop$members();
		if (members == null) return false;
		for (Gizmo m : new ArrayList<>(members)) {
			if (m instanceof Window) return true;
			if (m instanceof Group child && hasWindow(child, depth + 1)) return true;
		}
		return false;
	}
}