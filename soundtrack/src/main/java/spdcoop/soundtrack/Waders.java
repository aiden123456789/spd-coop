package spdcoop.soundtrack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Whether anybody in sight wades through water. */
final class Waders {
	/** {@code mine} is the hero of this window. */
	record Walker(Object who, int pos, boolean inWater, boolean mine) {}

	private static final class Track {
		int pos;
		float left;
	}

	private Object floor;
	private Map<Object, Track> tracks = new HashMap<>();

	/** One's own hero is heard until they are out of the water; others until a turn goes by without a step in it. */
	boolean tick(float dt, Object floor, List<Walker> inSight) {
		if (floor != this.floor) tracks.clear();
		this.floor = floor;
		Map<Object, Track> now = new HashMap<>();
		boolean heard = false;
		for (Walker w : inSight) {
			Track t = tracks.get(w.who);
			if (t == null) {
				t = new Track();
			} else if (!w.inWater) {
				t.left = 0;
			} else if (w.pos != t.pos) {
				t.left = w.mine ? Float.POSITIVE_INFINITY : Steps.TURN;
			} else {
				t.left -= dt;
			}
			t.pos = w.pos;
			now.put(w.who, t);
			heard |= t.left > 0;
		}
		tracks = now;
		return heard;
	}
}
