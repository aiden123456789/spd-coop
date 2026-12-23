package spdcoop.realtime.logic;

/** How solid each message in the log is. */
public final class LogFade {
	/** Messages that can be seen at one time. */
	public static final int MOST = 5;
	private static final int SOLID = 3;
	private static final float[] SOFT = {0.5f, 0.2f};
	/** However few messages there are, they do not reach further up than about this many lines. */
	private static final float ROOM = 7;

	private LogFade() {}

	/**
	 * @param age how many messages are newer
	 * @param lines how many lines those take up
	 */
	public static float alpha(int age, float lines) {
		if (age == 0) return 1; // whatever its length
		float byAge = age < SOLID ? 1 : age < MOST ? SOFT[age - SOLID] : 0;
		return Math.min(byAge, Math.max(0, Math.min(1, ROOM - lines)));
	}

	/** A message always takes up a line. */
	public static int rows(int lines) { return Math.max(1, lines); }
}
