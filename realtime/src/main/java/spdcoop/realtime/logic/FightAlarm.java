package spdcoop.realtime.logic;

/** Says when a fight begins. An enemy that slips behind a corner for a moment does not begin a new one. */
public final class FightAlarm {
	private final float quiet;
	private float now, lastFight = Float.NEGATIVE_INFINITY;

	/** {@code quiet}: seconds without a fight before the next one counts as new. */
	public FightAlarm(float quiet) { this.quiet = quiet; }

	/** Called every frame. True once, as a new fight begins. */
	public boolean update(float elapsed, boolean fighting) {
		now += elapsed;
		if (!fighting) return false;
		boolean fresh = now - lastFight > quiet;
		lastFight = now;
		return fresh;
	}
}
