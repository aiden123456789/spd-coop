package spdcoop.client;

import java.util.List;

/** Going round the friends that can be watched. */
final class WatchList {
	private WatchList() {}

	/** The next of {@code ids} after {@code current} in that direction, round the ends; -1 if there is none. */
	static int next(List<Integer> ids, int current, int dir) {
		if (ids.isEmpty()) return -1;
		int at = ids.indexOf(current);
		if (at < 0) return ids.get(dir > 0 ? 0 : ids.size() - 1);
		return ids.get(Math.floorMod(at + dir, ids.size()));
	}
}
