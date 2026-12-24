package spdcoop.soundtrack;

import java.util.function.Consumer;

/**
 * Which of our sounds takes the place of the game's for a hit. The game has five of them, named after the weapon; to us
 * a weapon is sharp or it is not. For a strong hit it plays another one on top, before or after, which is then left out.
 */
final class Blows {
	static final String BLUNT = "hit_blunt.ogg", PUNCTURE = "hit_puncture.ogg", SNEAK = "hit_dagger_sneak.ogg";
	/** What belongs together is played at the same moment, but for an arrow's strong hit, which comes an eighth of a second late. */
	static final float TOGETHER = 0.2f;
	/** A spell is heard when the swing that began with it is done. */
	static final float SWING = 1;

	private final Consumer<String> play;
	private float sneak, sharp, magic, spell, struck, waiting;
	private Runnable strong;

	Blows(Consumer<String> play) { this.play = play; }

	void sneak() { sneak = TOGETHER; }
	void sharp() { sharp = TOGETHER; }
	/** Magic hits something; the holy lance adds a stab to that. */
	void magic() { magic = TOGETHER / 2; }
	void spell() { spell = SWING; }

	/** Returns whether ours is played instead. */
	boolean hit(boolean blade, boolean stab) {
		if (stab && magic > 0) return false;
		play.accept(sneak > 0 ? SNEAK : blade || sharp > 0 ? PUNCTURE : BLUNT);
		sneak = sharp = 0;
		struck = TOGETHER;
		strong = null;
		return true;
	}

	/** Returns whether it is kept back. {@code original} plays it after all, when no hit comes with it. */
	boolean strong(Runnable original) {
		if (spell > 0) return false;
		if (struck > 0) return true;
		if (strong != null) strong.run();
		strong = original;
		waiting = TOGETHER;
		return true;
	}

	void tick(float dt) {
		sneak -= dt;
		sharp -= dt;
		magic -= dt;
		spell -= dt;
		struck -= dt;
		if (strong == null || (waiting -= dt) > 0) return;
		Runnable late = strong;
		strong = null;
		late.run();
	}

	void clear() {
		sneak = sharp = magic = spell = struck = 0;
		strong = null;
	}
}
