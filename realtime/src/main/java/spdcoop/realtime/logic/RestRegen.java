package spdcoop.realtime.logic;

/** Slow healing for a hero who stands still with no enemy near. */
public final class RestRegen {
	private static final float EPS = 1e-4f;
	private final float stillFor, interval;
	private float lastMove, lastUpdate, partial;

	public RestRegen(float stillFor, float interval) {
		this.stillFor = Math.max(0f, stillFor);
		this.interval = interval > 0 ? interval : 1f;
	}

	/** @return whole HP to add now */
	public int update(float now, boolean moved, boolean enemyNear, boolean canHeal) {
		float prev = lastUpdate;
		lastUpdate = now;
		if (moved) { lastMove = now; partial = 0; return 0; }
		if (enemyNear || !canHeal) { partial = 0; return 0; }
		float from = Math.max(lastMove + stillFor, prev);
		if (now > from) partial += (now - from) / interval;
		int whole = (int) Math.floor(partial + EPS);
		if (whole <= 0) return 0;
		partial = Math.max(0f, partial - whole);
		return whole;
	}
}
