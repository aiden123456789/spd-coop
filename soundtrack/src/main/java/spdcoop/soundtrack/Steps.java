package spdcoop.soundtrack;

/** What the hero walks through. */
final class Steps {
	enum Ground { OTHER, WATER, GRASS }

	/** The grass falls silent when a turn went by without another step into some. */
	static final float TURN = 0.8f;
	private static final float IN = 0.08f, OUT = 0.35f;

	private final Deck deck;
	private Object floor;
	private int pos;
	private boolean wading;
	private Clip cup;
	private boolean second;
	private float cupLeft, cupLevel;
	private boolean grass, held;
	private float grassLeft, grassLevel;

	Steps(Deck deck) { this.deck = deck; }

	/** {@code floor} is null when there is no hero on one. */
	void tick(float dt, Object floor, int pos, Ground ground) {
		boolean stepped = floor != null && floor == this.floor && pos != this.pos;
		if (floor == null || floor != this.floor) {
			wading = false;
			grassLeft = 0;
		}
		this.floor = floor;
		this.pos = pos;
		if (ground != Ground.WATER) wading = false;
		else if (stepped) wading = true;
		if (stepped) grassLeft = ground == Ground.GRASS ? TURN : 0;
		else grassLeft -= dt;
		water(dt);
		grass(dt);
	}

	/** One cup of ice after the other, for as long as the hero is in the water. The next puddle starts with the other one. */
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
		floor = null;
		grassLeft = 0;
	}
}
