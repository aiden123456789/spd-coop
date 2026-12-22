package spdcoop.realtime.logic;

/** Remembers one attack press so a slightly early press still counts. */
public final class PressBuffer {
	public static final int NONE = -2;
	private final float window;
	private boolean has;
	private float at;
	private int target = -1;

	public PressBuffer(float window) { this.window = window; }

	public void press(float now, int targetId) { has = true; at = now; target = targetId; }

	public boolean pending(float now) {
		if (!has) return false;
		float age = now - at;
		return window <= 0 ? age == 0 : age >= 0 && age <= window;
	}

	/** A press that still counts now goes on counting. */
	public void keep(float now) { if (pending(now)) at = now; }

	public int target() { return has ? target : -1; }

	public int take(float now) {
		boolean ok = pending(now);
		int t = target;
		clear();
		return ok ? t : NONE;
	}

	public void clear() { has = false; target = -1; }
}
