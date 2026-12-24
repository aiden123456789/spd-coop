package spdcoop.controller;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.Pixmap;
import com.watabou.input.ControllerHandler;
import spdcoop.controller.logic.MouseMoves;
import spdcoop.controller.mixin.CursorAccess;

/** The mouse's pointer is only there for whoever uses the mouse. With a controller there is the controller's cursor, or none. */
public final class MousePointer {
	static final MouseMoves MOVES = new MouseMoves();
	/** Nothing to see. The mouse stays free to leave the window, which it would not be if the game caught it. */
	private static Cursor blank;
	private static boolean hidden;

	private MousePointer() {}

	/** Called every frame. */
	static void frame() {
		boolean hide = ControllerHandler.controllerActive;
		if (hide == hidden) return;
		if (hide && blank == null) {
			Pixmap nothing = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
			blank = Gdx.graphics.newCursor(nothing, 0, 0);
			nothing.dispose();
		}
		Cursor its = CursorAccess.spdcoop$current();
		if (hide) Gdx.graphics.setCursor(blank);
		else if (its != null) Gdx.graphics.setCursor(its);
		else Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
		hidden = hide;
	}

	/** The game has set its own again, as it does when the size of the interface changes. */
	public static void replaced() { hidden = false; }

	/** The controller's cursor comes or goes. The game then moves the mouse to it, which nobody has done by hand. */
	public static void swapped() { MOVES.lost(); }

	/** The mouse has moved. False if that is to be ignored; otherwise the mouse is what the player uses now. */
	public static boolean moved(int x, int y) {
		if (!ControllerHandler.controllerActive) return true;
		if (!MOVES.meant(x, y)) return false;
		ControllerHandler.controllerActive = false;
		return true;
	}
}
