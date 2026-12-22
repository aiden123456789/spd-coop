package spdcoop.realtime.logic;

/**
 * The beat that a fight goes by: one at every whole number of turns on the floor's clock, the same
 * for everyone there. An action that takes whole turns ends on a beat. Quicker creatures act on
 * halves, thirds or quarters of one. What takes an odd time, such as swinging a weapon that is too
 * heavy, stays on the beat too: the difference is remembered and makes up a beat now and then.
 */
public final class Beat {
	/** Turns after a beat in which an action still counts as on it. */
	public static final float GRACE = 0.25f;
	private static final float[] PARTS = {1, 1 / 2f, 1 / 3f, 1 / 4f};
	private static final float EPS = 0.02f;
	/** The clock adds up small steps. A hair before a beat is on it. */
	private static final float HAIR = 1e-3f;

	/** Turns that one creature's odd actions are behind (or, below zero, ahead of) their true speed. */
	private float owed;

	/** When an action ends that starts at {@code start} and takes {@code turns}. */
	public float end(float start, float turns) {
		for (float part : PARTS) {
			int n = Math.round(turns / part);
			if (n >= 1 && Math.abs(turns - n * part) < EPS) return Math.round((start + turns) / part) * part;
		}
		// As fast as it should be on average, one beat (or half a beat) at a time.
		float part = turns >= 1 ? 1 : turns >= 0.5f ? 0.5f : 0.25f;
		float from = Math.round(start * 4) / 4f, want = from + turns + owed;
		float end = Math.max(Math.round(want / part) * part, from + part);
		owed = Math.max(-1, Math.min(1, want - end));
		return end;
	}

	/** How far it is from the last beat to the next one, from 0 to 1. */
	public static float phase(float now) { return Math.max(0, now - (float) Math.floor(now + HAIR)); }

	public static float next(float now) { return (float) Math.floor(now + HAIR) + 1; }

	/** Whether someone who was free may act now: just after a beat, or just after their own last action. */
	public static boolean open(float now, float freeSince) {
		return phase(now) < GRACE || now - freeSince < GRACE;
	}
}
