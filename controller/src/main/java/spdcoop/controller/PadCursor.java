package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.watabou.input.ControllerHandler;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;

/** The cursor that a controller moves. */
final class PadCursor {
	private PadCursor() {}

	static boolean shown() { return ControllerHandler.controllerPointerActive(); }

	static void hide() {
		if (shown()) ControllerHandler.setControllerPointer(false);
	}

	static void to(PointF screen) {
		ControllerHandler.setControllerPointer(true);
		ControllerHandler.updateControllerPointer(screen, true);
	}

	static void to(Button b) {
		Camera c = b.camera();
		if (c == null) return;
		Point p = c.cameraToScreen(b.centerX(), b.centerY());
		to(new PointF(p.x, p.y));
	}

	/** On a creature, or in the middle of the screen if it cannot be shown there. */
	static void to(Char c) {
		if (c == null || c.sprite == null || Camera.main == null) {
			to(new PointF(Game.width / 2f, Game.height / 2f));
			return;
		}
		PointF at = c.sprite.center();
		Point p = Camera.main.cameraToScreen(at.x, at.y);
		to(new PointF(Math.max(0, Math.min(Game.width - 1, p.x)), Math.max(0, Math.min(Game.height - 1, p.y))));
	}

	static void toHero() { to(Dungeon.hero); }

	static boolean over(Button b) {
		if (!shown() || b == null || !b.isVisible() || b.camera() == null) return false;
		PointF s = ControllerHandler.getControllerPointerPos(), p = b.camera().screenToCamera((int) s.x, (int) s.y);
		return p.x >= b.left() && p.x < b.right() && p.y >= b.top() && p.y < b.bottom();
	}

	static void click(boolean down) { Game.inputHandler.emulateTouch(ControllerHandler.CONTROLLER_POINTER_ID, PointerEvent.LEFT, down); }
}
