package spdcoop.soundtrack;

import java.util.ArrayList;
import java.util.List;

/**
 * The scroll is heard first and the game's own sound for it after that. The two come in either order,
 * the reading hero and the sound, so a sound that may belong to a scroll waits a moment to find out.
 */
final class Reading {
	/** This far apart they still belong together. */
	static final float TOGETHER = 0.06f;

	private final Runnable scroll;
	private final float seconds;
	private final List<Runnable> waiting = new ArrayList<>();
	/** Until the sounds that wait are let go. */
	private float left;
	/** Since a hero began to read. */
	private float since = Float.MAX_VALUE;

	Reading(Runnable scroll, float seconds) {
		this.scroll = scroll;
		this.seconds = seconds;
	}

	/** A hero in sight reads a scroll. */
	void reads() {
		scroll.run();
		since = 0;
		left = seconds;
	}

	/** One of the game's sounds that scrolls make. False if it is to be played as ever. */
	boolean waits(Runnable sound) {
		boolean reading = left > 0 && since <= TOGETHER;
		if (!reading && left > TOGETHER) return false; // something else, in the middle of a scroll
		if (waiting.isEmpty() && !reading) left = TOGETHER;
		waiting.add(sound);
		return true;
	}

	void tick(float dt) {
		if (since < 1) since += dt;
		if (left <= 0 || (left -= dt) > 0) return;
		List<Runnable> now = new ArrayList<>(waiting);
		waiting.clear();
		for (Runnable r : now) r.run();
	}

	void clear() {
		waiting.clear();
		left = 0;
		since = Float.MAX_VALUE;
	}
}
