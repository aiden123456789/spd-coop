package spdcoop.realtime.logic;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Remembers the turns that everyone in a fight took, and guesses the next ones. All times are in seconds. */
public final class TurnLog {
	/** {@code WAIT} is a beat that someone lets pass without doing anything. */
	public enum Kind { TAKEN, NEXT, WAIT }
	private record Hit(float at, int damage) {}
	public record Turn(float from, float until, Kind kind) {}

	/** What was known of the same turn before may be off by this much. */
	private static final float SAME = 0.08f;
	/** The clock runs a moment past the end of a turn before the next one starts. */
	private static final float LATE = 0.12f;
	private static final float KEEP = 6;
	private static final float LEAST = 0.05f;
	/** A blow may land this long before the turn it belongs to is known to have begun. */
	private static final float EARLY = 0.1f;

	private final Map<Integer, Deque<Turn>> turns = new HashMap<>();
	private final Map<Integer, Deque<Hit>> hits = new HashMap<>();

	public void clear() {
		turns.clear();
		hits.clear();
	}

	/** Someone dealt this much damage. */
	public void hit(int id, float at, int damage) {
		Deque<Hit> mine = hits.computeIfAbsent(id, k -> new ArrayDeque<>());
		mine.add(new Hit(at, damage));
		while (mine.peekFirst().at < at - KEEP) mine.pollFirst();
	}

	/** All the damage dealt in one of the turns that {@link #between} gave: what landed after it began and before the next did. */
	public int damage(int id, Turn t) {
		Deque<Hit> mine = hits.get(id);
		if (mine == null || t.kind != Kind.TAKEN) return 0;
		float next = Float.MAX_VALUE;
		for (Turn o : turns.get(id)) if (o.from > t.from) next = Math.min(next, o.from);
		int sum = 0;
		for (Hit h : mine) if (h.at >= t.from - EARLY && h.at < next - EARLY) sum += h.damage;
		return sum;
	}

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
			if (from - last.from >= LEAST) mine.add(new Turn(last.from, from, Kind.TAKEN));
		}
		mine.add(new Turn(from, until, Kind.TAKEN));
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

	/**
	 * Every turn of theirs between two moments, the oldest first. Those after the last one known are as
	 * long as it was, starting on the next beat for someone who does nothing. {@code onBeat} is a moment
	 * at which there was one, for whoever has not done anything at all.
	 */
	public List<Turn> between(int id, float now, float start, float end, float beat, float onBeat) {
		List<Turn> out = new ArrayList<>();
		Deque<Turn> mine = turns.get(id);
		if (mine == null || mine.isEmpty()) {
			if (beat <= 0) return out;
			float at = onBeat + (float) Math.floor((now - onBeat) / beat) * beat;
			out.add(new Turn(at, at + beat, Kind.WAIT));
			for (at += beat; at < end; at += beat) out.add(new Turn(at, at + beat, Kind.NEXT));
			return out;
		}
		for (Turn t : mine) if (t.until > start && t.from < end) out.add(t);
		Turn last = mine.peekLast();
		float length = last.until - last.from, at = last.until;
		if (beat > 0 && now > at + LATE) {
			at += (float) Math.floor((now - at) / beat) * beat;
			out.add(new Turn(at, at + beat, Kind.WAIT));
			at += beat;
		}
		for (; at < end; at += length) out.add(new Turn(at, at + length, Kind.NEXT));
		return out;
	}
}
