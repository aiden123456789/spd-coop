package spdcoop.controller.logic;

/**
 * Takes out what a stick does when it is let go. It springs past its centre and for a moment looks as
 * if it were pushed the other way, which is a step back in a menu or in the dungeon. A push the other
 * way that lasts is real and comes through.
 */
public final class StickFilter {
	private static final float PUSHED = 0.5f, SETTLES = 0.12f;

	/** The last real push, and how long ago it was. */
	private float lastX, lastY, since = Float.POSITIVE_INFINITY;
	private float x, y;

	public void update(float rawX, float rawY, float seconds) {
		since += seconds;
		x = rawX;
		y = rawY;
		if (since < SETTLES && rawX * lastX + rawY * lastY < 0) {
			x = y = 0;
			return;
		}
		if (rawX * rawX + rawY * rawY < PUSHED * PUSHED) return;
		lastX = rawX;
		lastY = rawY;
		since = 0;
	}

	public float x() { return x; }
	public float y() { return y; }

	/** Which way a menu goes when it is asked to go both ways at once: the way the stick is pushed more. */
	public static boolean sideways(float x, float y) { return Math.abs(x) > Math.abs(y); }
}
