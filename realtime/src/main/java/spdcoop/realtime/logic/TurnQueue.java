package spdcoop.realtime.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Whose turn comes next: the ones who are done first, and nobody twice before everyone had theirs. */
public final class TurnQueue {
	/** Someone who takes part, and when the turn they are taking ends. */
	public record Entry(int who, float free) {}

	/** Turns that end this close together end at once. The order is then the given one. */
	private static final float SAME = 0.06f;

	private TurnQueue() {}

	/** The next {@code count} to act. {@code justActed} goes last among those who are free at the same time. */
	public static List<Integer> next(List<Entry> all, int justActed, float now, int count) {
		List<Entry> order = new ArrayList<>(all);
		order.sort(Comparator.comparingDouble(e -> Math.max(now, e.free)));
		for (int i = 0; i + 1 < order.size(); i++) {
			Entry e = order.get(i), after = order.get(i + 1);
			if (e.who == justActed && Math.max(now, after.free) - Math.max(now, e.free) < SAME) {
				order.set(i, after);
				order.set(i + 1, e);
			}
		}
		List<Integer> out = new ArrayList<>();
		for (Entry e : order) if (out.size() < count) out.add(e.who);
		return out;
	}
}
