package spdcoop.soundtrack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Whether anybody in sight steps into water: every cell of it counts, but standing in it does not. */
final class Waders {
	record Walker(Object who, int pos, boolean inWater) {}

	private Object floor;
	private Map<Object, Integer> were = new HashMap<>();

	/** Whoever only now came into sight has not stepped anywhere yet. */
	boolean look(Object floor, List<Walker> inSight) {
		if (floor != this.floor) were.clear();
		this.floor = floor;
		Map<Object, Integer> now = new HashMap<>();
		boolean splashed = false;
		for (Walker w : inSight) {
			Integer was = were.get(w.who);
			splashed |= w.inWater && was != null && was != w.pos;
			now.put(w.who, w.pos);
		}
		were = now;
		return splashed;
	}
}
