package spdcoop.soundtrack;

/** What {@link Score} needs from whatever makes the sound. */
interface Deck {
	/** From the beginning, at this level. */
	void start(Clip clip, boolean loop, float level);

	/** 0 is silent and 1 is as loud as the recording. */
	void level(Clip clip, float level);

	void stop(Clip clip);
}
