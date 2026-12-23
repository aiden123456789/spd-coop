package spdcoop.realtime.logic;

/** How solid each message in the log is. */
public final class LogFade {
	/** How many messages above the newest stay solid: the player's choice. */
	public static final int USUAL = 3, LEAST = 1, MOST = 6;
	private static final float[] SOFT = {0.5f, 0.2f};

	private LogFade() {}

	/** Messages that can be seen at one time, the newest and the fading ones included. */
	public static int seen(int above) { return 1 + above + SOFT.length; }

	/**
	 * @param age how many messages are newer
	 * @param lines how many lines those take up
	 * @param above how many above the newest stay solid
	 */
	public static float alpha(int age, float lines, int above) {
		if (age == 0) return 1; // whatever its length
		float byAge = age <= above ? 1 : age < seen(above) ? SOFT[age - above - 1] : 0;
		// However few messages there are, they do not reach further up than about this many lines.
		float room = seen(above) + 1;
		return Math.min(byAge, Math.max(0, Math.min(1, room - lines)));
	}

	/** A message always takes up a line. */
	public static int rows(int lines) { return Math.max(1, lines); }
}
