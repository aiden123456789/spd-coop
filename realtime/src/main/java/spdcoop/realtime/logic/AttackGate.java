package spdcoop.realtime.logic;

/** When one creature may attack next. Times are seconds on one clock. */
public final class AttackGate {
	private float readyAt;
	private boolean engaged;

	/** Clock steps add up with rounding error; a hair early still counts as on time. */
	private static final float EPS = 1e-4f;

	public boolean ready(float now) { return now + EPS >= readyAt; }

	/** First contact with a target: wait {@code windup} before the first swing. */
	public void engage(float now, float windup) {
		if (engaged) return;
		engaged = true;
		readyAt = Math.max(readyAt, now + Math.max(0f, windup));
	}

	public void disengage() { engaged = false; }

	public void attacked(float now, float cooldown) { readyAt = now + Math.max(0f, cooldown); }

	public float readyAt() { return readyAt; }

	public boolean engaged() { return engaged; }
}
