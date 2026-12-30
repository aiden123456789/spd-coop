package spdcoop.realtime.logic;

/** When one creature may attack next. Times are seconds on one clock. */
public final class AttackGate {
	private float readyAt;
	private boolean engaged, winding;

	/** Clock steps add up with rounding error; a hair early still counts as on time. */
	private static final float EPS = 1e-4f;

	public boolean ready(float now) { return now + EPS >= readyAt; }

	/** First contact with a target: wait {@code windup} before the first swing. */
	public void engage(float now, float windup) {
		if (engaged) return;
		engaged = true;
		winding = now + windup > readyAt;
		readyAt = Math.max(readyAt, now + Math.max(0f, windup));
	}

	public void disengage() { engaged = false; }

	public void attacked(float now, float cooldown) {
		winding = false;
		readyAt = now + Math.max(0f, cooldown);
	}

	/** Ends a wind-up at once. False if it is not one that holds the attack back. */
	public boolean provoke(float now) {
		if (!winding || !engaged || ready(now)) return false;
		winding = false;
		readyAt = now;
		return true;
	}

	/** The clock was set forward by this, or back if it is below zero. What is left to wait stays the same. */
	public void move(float by) { readyAt += by; }

	public float readyAt() { return readyAt; }

	public boolean engaged() { return engaged; }
}
