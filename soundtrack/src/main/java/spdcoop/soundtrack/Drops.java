package spdcoop.soundtrack;

import java.util.function.Consumer;

/**
 * An item that is put down is heard as it lands, in place of the game's own sound for that. In a network
 * game an item that joins others on the floor does not fall, so then it is heard after the same time anyway.
 */
final class Drops {
	/** An item is in the air for 0.4 seconds. */
	static final float FALL = 0.45f;
	/** For how long after that a landing still belongs to it. */
	static final float LATE = 0.3f;

	private final Consumer<String> play;
	private String falling;
	private float left;

	Drops(Consumer<String> play) { this.play = play; }

	void dropped(String file) {
		if (falling != null) play.accept(falling);
		falling = file;
		left = FALL;
	}

	/** The game is about to play an item's landing. Returns whether it is one that was put down. */
	boolean lands() {
		if (left <= 0) return false;
		if (falling != null) play.accept(falling);
		falling = null;
		left = 0;
		return true;
	}

	void tick(float dt) {
		if (left <= 0 || (left -= dt) > 0) return;
		left = 0;
		if (falling == null) return;
		play.accept(falling);
		falling = null;
		left = LATE;
	}

	void clear() {
		falling = null;
		left = 0;
	}
}
