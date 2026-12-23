package spdcoop.soundtrack;

/** Water and grass that somebody in sight walks through. However many they are, each is heard once. */
final class Steps {
	/** The grass falls silent when a turn went by without another step into some. */
	static final float TURN = 0.8f;
	private static final float IN = 0.08f, OUT = 0.35f;

	private final Deck deck;
	private boolean wading;
	private Clip cup;
	private boolean second;
	private float cupLeft, cupLevel;
	private boolean grass, held;
	private float grassLeft, grassLevel;

	Steps(Deck deck) { this.deck = deck; }

	/**
	 * @param wading  whether anybody is walking in water
	 * @param rustled whether somebody just went through tall grass or a plant
	 */
	void tick(float dt, boolean wading, boolean rustled) {
		this.wading = wading;
		grassLeft = rustled ? TURN : grassLeft - dt;
		water(dt);
		grass(dt);
	}

	/** One cup of ice after the other, for as long as anybody wades. The next puddle starts with the other one. */
	private void water(float dt) {
		if (cup == null) {
			if (wading) pour(1);
			return;
		}
		float was = cupLevel;
		cupLevel = wading ? Math.min(1, cupLevel + dt / IN) : cupLevel - dt / OUT;
		if (cupLevel <= 0) {
			deck.stop(cup);
			cup = null;
			return;
		}
		if (cupLevel != was) deck.level(cup, cupLevel);
		if ((cupLeft -= dt) > 0) return;
		deck.stop(cup);
		cup = null;
		if (wading) pour(1);
	}

	private void pour(float level) {
		cup = second ? Clip.CUP_OF_ICE_2 : Clip.CUP_OF_ICE;
		second = !second;
		cupLeft = cup.seconds;
		cupLevel = level;
		deck.start(cup, 0, false, level);
	}

	/** Goes on where it stopped, so that a single tuft doesn't always sound the same. */
	private void grass(float dt) {
		boolean on = grassLeft > 0;
		if (!grass) {
			if (!on) return;
			grass = true;
			grassLevel = 1;
			deck.start(Clip.GRASS, 0, true, 1);
			return;
		}
		if (held) {
			if (!on) return;
			held = false;
			deck.hold(Clip.GRASS, false);
		}
		float was = grassLevel;
		grassLevel = Math.max(0, Math.min(1, grassLevel + (on ? dt / IN : -dt / OUT)));
		if (grassLevel != was) deck.level(Clip.GRASS, grassLevel);
		if (grassLevel == 0) {
			held = true;
			deck.hold(Clip.GRASS, true);
		}
	}

	void clear() {
		if (cup != null) deck.stop(cup);
		if (grass) deck.stop(Clip.GRASS);
		cup = null;
		grass = held = wading = false;
		grassLeft = 0;
	}
}
