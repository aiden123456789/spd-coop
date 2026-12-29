package spdcoop.realtime.logic;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/** Remembers the turns that everyone in a fight took. All times are in seconds. */
public final class TurnLog {
	private record Turn(float from, float until) {}

	/** What was known of the same turn before may be off by this much. */
	private static final float SAME = 0.08f;
	private static final float KEEP = 6;
	private static final float LEAST = 0.05f;

	private final Map<Integer, Deque<Turn>> turns = new HashMap<>();

	public void clear() { turns.clear(); }

	/** Someone began a turn. Being told of the same one again only corrects it. */
	public void add(int id, float from, float until) {
		if (until - from < LEAST) return;
		Deque<Turn> mine = turns.computeIfAbsent(id, k -> new ArrayDeque<>());
		Turn last = mine.peekLast();
		if (last != null && Math.abs(last.from - from) < SAME) {
			mine.pollLast();
			from = last.from;
		} else if (last != null && from < last.from) {
			return; // old news
		} else if (last != null && from < last.until) { // cut short
			mine.pollLast();
			if (from - last.from >= LEAST) mine.add(new Turn(last.from, from));
		}
		mine.add(new Turn(from, until));
		while (mine.peekFirst().until < until - KEEP) mine.pollFirst();
	}

	/** When the last turn known of this one ends, or 0. */
	public float end(int id) {
		Deque<Turn> mine = turns.get(id);
		return mine == null || mine.isEmpty() ? 0 : mine.peekLast().until;
	}

	/** Whether this one has taken a turn lately. */
	public boolean fights(int id, float now) {
		Deque<Turn> mine = turns.get(id);
		return mine != null && !mine.isEmpty() && now - mine.peekLast().until < KEEP / 2;
	}
}
