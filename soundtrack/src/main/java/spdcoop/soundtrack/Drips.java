package spdcoop.soundtrack;

import java.util.Random;

/** Water drips somewhere in the dungeon, now and then, whatever else plays. There are two of these, and neither minds the other. */
final class Drips {
	/** How long the first is heard each time, somewhere from its long recording, and the second, which is all there is of it. */
	static final float SECONDS = 5, CAVE = 3.95f;
	static final float LEAST = 5, MOST = 30;

	private final Runnable drip;
	private final float seconds;
	private final Random random;
	private float wait = -1;

	Drips(Runnable drip, float seconds, Random random) {
		this.drip = drip;
		this.seconds = seconds;
		this.random = random;
	}

	/** Only while in the dungeon. */
	void tick(float dt) {
		if (wait < 0) wait = pause();
		if ((wait -= dt) > 0) return;
		drip.run();
		wait = seconds + pause();
	}

	private float pause() { return LEAST + random.nextFloat() * (MOST - LEAST); }

	void clear() { wait = -1; }
}
