package spdcoop.soundtrack;

import java.util.Random;

/** Water drips somewhere in the dungeon, now and then, whatever else plays. */
final class Drips {
	/** How long it is heard each time. */
	static final float SECONDS = 5;
	static final float LEAST = 5, MOST = 30;

	private final Deck deck;
	private final Random random;
	private float wait = -1;

	Drips(Deck deck, Random random) {
		this.deck = deck;
		this.random = random;
	}

	/** Only while in the dungeon. */
	void tick(float dt) {
		if (wait < 0) wait = pause();
		if ((wait -= dt) > 0) return;
		deck.drip(random.nextFloat());
		wait = SECONDS + pause();
	}

	private float pause() { return LEAST + random.nextFloat() * (MOST - LEAST); }

	void clear() { wait = -1; }
}
