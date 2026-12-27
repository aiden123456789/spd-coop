package spdcoop.splitscreen;

import com.badlogic.gdx.InputProcessor;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The computer has one keyboard, and Windows gives it to the first player's window. When somebody else plays with it, this stands
 * before the game's own input and passes every key on to their window. The mouse needs none of that: it works where it points.
 */
final class Keyboard implements InputProcessor {
	private static final char DOWN = 'd', UP = 'u', TYPED = 't';

	private final InputProcessor own;
	/** Takes the lines for the other window, or null while the keyboard is this window's. */
	private Consumer<String> other;
	private final Set<Integer> held = new LinkedHashSet<>();

	Keyboard(InputProcessor own) { this.own = own; }

	/** Whoever had it so far is told that the keys which are down are released, as they will not hear of it otherwise. */
	void give(Consumer<String> to) {
		for (int key : held) {
			if (other == null) own.keyUp(key);
			else other.accept(line(UP, key));
		}
		held.clear();
		other = to;
	}

	private static String line(char what, int which) { return what + " " + which; }

	/** In the other window: does what such a line says. */
	static void press(String line, InputProcessor in) {
		int which = Integer.parseInt(line.substring(2));
		switch (line.charAt(0)) {
			case DOWN -> in.keyDown(which);
			case UP -> in.keyUp(which);
			case TYPED -> in.keyTyped((char) which);
			default -> { }
		}
	}

	static boolean presses(String line, int key) { return line.equals(line(DOWN, key)); }

	@Override public boolean keyDown(int key) {
		held.add(key);
		if (other == null) return own.keyDown(key);
		other.accept(line(DOWN, key));
		return true;
	}

	@Override public boolean keyUp(int key) {
		boolean here = held.remove(key);
		if (other == null) return own.keyUp(key);
		if (here) other.accept(line(UP, key)); // or it went down before the keyboard was theirs
		return true;
	}

	@Override public boolean keyTyped(char c) {
		if (other == null) return own.keyTyped(c);
		other.accept(line(TYPED, c));
		return true;
	}

	@Override public boolean touchDown(int x, int y, int pointer, int button) { return own.touchDown(x, y, pointer, button); }
	@Override public boolean touchUp(int x, int y, int pointer, int button) { return own.touchUp(x, y, pointer, button); }
	@Override public boolean touchCancelled(int x, int y, int pointer, int button) { return own.touchCancelled(x, y, pointer, button); }
	@Override public boolean touchDragged(int x, int y, int pointer) { return own.touchDragged(x, y, pointer); }
	@Override public boolean mouseMoved(int x, int y) { return own.mouseMoved(x, y); }
	@Override public boolean scrolled(float x, float y) { return own.scrolled(x, y); }
}
