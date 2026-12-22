package spdcoop.realtime.logic;

/** How far along a hero's current turn is. Times are seconds on one clock. */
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

	/** From 0, just begun, to 1, free to act. */
	public float progress(float now) {
		if (now >= until || until <= from) return 1;
		return Math.max(0, (now - from) / (until - from));
	}
}
