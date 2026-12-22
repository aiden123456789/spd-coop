package spdcoop.client;

/**
 * Paces the steps of a held key or stick to the host's hero. The step on the screen is still going
 * on when the host has already said it is done, and asking for the next one right then turns a short
 * tap into two steps. All times are in seconds.
 */
final class StepHold {
	/** How long to wait for an answer to a step before asking again. */
	private static final float ANSWER = 0.1f;
	/** The next step is asked for this much early, so that a hero who keeps walking never stops. */
	private static final float EARLY = 0.03f;
	private static final float MOST_EARLY = 0.15f;

	private float trip, until;

	/** A message went to the host and back in this time. */
	void trip(float seconds) {
		if (seconds < 0) return;
		trip = trip == 0 ? seconds : trip + (seconds - trip) * 0.3f;
	}

	/** A step was asked for. */
	void asked(float now) { until = now + trip + ANSWER; }

	/** The host says a step was made, which takes the hero this long. */
	void stepped(float now, float seconds) { until = now + Math.max(0, seconds - Math.min(MOST_EARLY, EARLY + trip)); }

	/** Whether a held key has to wait before it asks for another step. */
	boolean waiting(float now) { return now < until; }
}
