package spdcoop.realtime.logic;

/** Which healing item to use up. */
public final class HealChoice {
	private HealChoice() {}

	/**
	 * The one that heals the least of those that heal everything {@code missing}, or else the one that
	 * heals the most. {@code amounts} says how much each heals, 0 for nothing. -1 if none does.
	 */
	public static int pick(int[] amounts, int missing) {
		int best = -1;
		for (int i = 0; i < amounts.length; i++) {
			if (amounts[i] <= 0) continue;
			if (best < 0) {
				best = i;
				continue;
			}
			boolean full = amounts[i] >= missing, bestFull = amounts[best] >= missing;
			if (full != bestFull ? full : full ? amounts[i] < amounts[best] : amounts[i] > amounts[best]) best = i;
		}
		return best;
	}
}
