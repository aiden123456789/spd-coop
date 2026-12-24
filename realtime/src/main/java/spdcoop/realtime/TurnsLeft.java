package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

/**
 * How many turns an effect has left, as the player reads it. The original's clock only ever stops on whole
 * turns, and it adds one for the turn the hero is about to take. Here the clock runs on between turns, so
 * the same sums gave parts of a turn, and a turn more than there was. A turn that has begun counts as one.
 */
public final class TurnsLeft {
	/** Seconds between two looks at the numbers under the effects. */
	private static final float LOOK = 0.1f;
	/** Clocks add up small steps, so a whole turn can be a hair more than that. */
	private static final float HAIR = 0.01f;
	private static float since;

	private TurnsLeft() {}

	/** Whether time runs by itself, here or at the host. */
	public static boolean counts() { return RealTime.active() || RealTime.replica != null; }

	public static float whole(float turns) { return (float) Math.ceil(turns - HAIR); }

	/** For an effect that ends when its time comes. While it is still there it has not ended, even if the host is a moment late to say so. */
	public static float until(float cooldown) { return Math.max(1, whole(cooldown)); }

	/** Called every frame. The numbers go on counting while the hero walks or cannot move. */
	public static void frame(float elapsed) {
		since += elapsed;
		if (since < LOOK) return;
		since = 0;
		BuffIndicator.refreshHero();
		BuffIndicator.refreshBoss();
	}
}
