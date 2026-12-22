package spdcoop.realtime.logic;

/** How far along a creature's current turn is. Times are on one clock. */
public final class TurnMeter {
	/** Differences this small are rounding, not a longer turn. */
	private static final float EPS = 0.01f;
	private float from, until;

	/** Something that takes this long starts now. If a turn already under way lasts longer, that one still counts. */
	public void begin(float now, float seconds) {
		if (seconds <= 0 || now + seconds <= until + EPS) return;
		from = now;
		until = now + seconds;
	}

	/** A turn that began and ends at known times. */
	public void set(float from, float until) {
		this.from = from;
		this.until = until;
	}

	public void clear() { set(0, 0); }

	public float from() { return from; }
	public float until() { return until; }

	/** Like {@link #progress}, but once the turn is over the beat goes on: another one passes every {@code length}. */
	public float beat(float now, float length) {
		if (now < until || length <= 0) return progress(now);
		return (now - until) % length / length;
	}

	/** From 0, just begun, to 1, free to act. */
	public float progress(float now) {
		if (now >= until || until <= from) return 1;
		return Math.max(0, (now - from) / (until - from));
	}
}
