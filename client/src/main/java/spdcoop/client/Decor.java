package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.noosa.Game;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * Some pictures on a floor show how things stand there: the gate behind the DM-300 and the wires around it, and the way out
 * behind Yog. The rules have them painted again when that changes. Those rules run on the host, so a window has to do it itself.
 */
final class Decor {
	private Decor() {}

	/** Paints again what may look different now. */
	static void repaint(Level l) {
		for (CustomTilemap t : l.customTiles) repaint(t);
		for (CustomTilemap t : l.customWalls) repaint(t);
	}

	private static void repaint(CustomTilemap t) {
		Method m = painter(t.getClass());
		if (m == null) return;
		try {
			m.invoke(t);
		} catch (InvocationTargetException | IllegalAccessException e) {
			Game.reportException(e); // an old picture is better than none
		}
	}

	/** What the game calls to paint this picture again, or null for one that never changes. It does nothing off the screen. */
	static Method painter(Class<?> picture) {
		for (Class<?> k = picture; k != null && k != CustomTilemap.class; k = k.getSuperclass()) {
			try {
				Method m = k.getDeclaredMethod("updateState");
				m.setAccessible(true);
				return m;
			} catch (NoSuchMethodException e) {
				// keep looking in the parent class
			}
		}
		return null;
	}
}
