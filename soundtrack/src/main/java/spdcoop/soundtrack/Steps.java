package spdcoop.soundtrack;

/** Water and grass that somebody in sight walks through. However many they are, each is heard once. */
final class Steps {
	/** The grass falls silent when a turn went by without another step into some. */
	static final float TURN = 0.8f;
	private static final float IN = 0.08f, OUT = 0.35f;

	/** How long the two wet footsteps are. */
	static final float SPLASH = 0.93f;

	private final Deck deck;
	private final Runnable splash;
	private float wet;
	private boolean grass, held;
	private float grassLeft, grassLevel;

	Steps(Deck deck, Runnable splash) {
		this.deck = deck;
		this.splash = splash;
	}

	/**
	 * @param splashed whether somebody just stepped into water
	 * @param rustled  whether somebody just went through tall grass or a plant
	 */
	void tick(float dt, boolean splashed, boolean rustled) {
		grassLeft = rustled ? TURN : grassLeft - dt;
		water(dt, splashed);
		grass(dt);
	}

	/** Two footsteps for each step into water, but no more than one after the other when they come fast. */
	private void water(float dt, boolean splashed) {
		wet -= dt;
		if (!splashed || wet > 0) return;
		splash.run();
		wet = SPLASH;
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
		if (grass) deck.stop(Clip.GRASS);
		grass = held = false;
		wet = 0;
		grassLeft = 0;
	}
}
