package spdcoop.controller.logic;

/** Going left and right through the quickslots. */
public final class SlotWalk {
	private SlotWalk() {}

	/**
	 * The next shown slot in that direction, round the ends. {@code at} is the slot the cursor is on, or -1,
	 * and then {@code last}, the one it was on before, comes first. -1 if no slot is shown.
	 */
	public static int next(boolean[] shown, int at, int last, int dir) {
		if (at < 0 && last >= 0 && last < shown.length && shown[last]) return last;
		int n = shown.length, from = at >= 0 ? at : dir > 0 ? -1 : n;
		for (int i = 1; i <= n; i++) {
			int s = Math.floorMod(from + dir * i, n);
			if (shown[s]) return s;
		}
		return -1;
	}
}
