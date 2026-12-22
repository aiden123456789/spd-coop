package spdcoop.server;

/** How often something may happen: some at once, and then so many a second. */
final class Allowance {
	private final float most, perSecond;
	private float left;
	private long last;

	Allowance(int atOnce, float perSecond, long now) {
		most = left = atOnce;
		this.perSecond = perSecond;
		last = now;
	}

	/** Uses one up. False when there is none left yet. */
	boolean take(long now) {
		left = Math.min(most, left + Math.max(0, now - last) / 1000f * perSecond);
		last = now;
		if (left < 1) return false;
		left--;
		return true;
	}
}
