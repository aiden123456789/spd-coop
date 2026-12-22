package spdcoop.realtime.logic;

/**
 * The beat that a fight goes by: one at every whole number of turns on the floor's clock, the same
 * for everyone there. An action that takes whole turns ends on a beat. Quicker creatures act on
 * halves, thirds or quarters of one. Anything odder keeps its own time.
 */
public final class Beat {
	/** Turns after a beat in which an action still counts as on it. */
	public static final float GRACE = 0.25f;
	private static final float[] PARTS = {1, 1 / 2f, 1 / 3f, 1 / 4f};
	private static final float EPS = 0.02f;
	/** The clock adds up small steps. A hair before a beat is on it. */
	private static final float HAIR = 1e-3f;

	private Beat() {}

	/** When an action ends that starts at {@code start} and takes {@code turns}. */
	public static float end(float start, float turns) {
		for (float part : PARTS) {
			int n = Math.round(turns / part);
			if (n >= 1 && Math.abs(turns - n * part) < EPS) return Math.round((start + turns) / part) * part;
		}
		return start + turns;
	}

	/** How far it is from the last beat to the next one, from 0 to 1. */
	public static float phase(float now) { return Math.max(0, now - (float) Math.floor(now + HAIR)); }

	public static float next(float now) { return (float) Math.floor(now + HAIR) + 1; }

	/** Whether someone who was free may act now: just after a beat, or just after their own last action. */
	public static boolean open(float now, float freeSince) {
		return phase(now) < GRACE || now - freeSince < GRACE;
	}
}
