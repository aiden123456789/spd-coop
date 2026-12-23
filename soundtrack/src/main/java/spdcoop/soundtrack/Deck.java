package spdcoop.soundtrack;

/** What the rules of the soundtrack need from whatever makes the sound. */
interface Deck {
	/** From the beginning, at this level. {@code take} is which of the clip's recordings, see {@link Clip#file}. */
	void start(Clip clip, int take, boolean loop, float level);

	/** 0 is silent and 1 is as loud as the recording. */
	void level(Clip clip, float level);

	/** Stops where it is, or goes on from there. */
	void hold(Clip clip, boolean held);

	void stop(Clip clip);

	/** A few seconds of dripping water, from somewhere in the recording: 0 is its start and 1 the latest that fits. */
	void drip(float from);
}
