package spdcoop.controller.logic;

import java.util.function.IntPredicate;

/** Which quickslot takes over when the item of another is used up. */
public final class NextSlot {
	private NextSlot() {}

	/** The next slot after {@code from}, round the end, with the same item, or else with one of its kind. -1 if there is none. */
	public static int after(int from, int count, IntPredicate same, IntPredicate alike) {
		for (IntPredicate fits : new IntPredicate[] {same, alike})
			for (int i = 1; i < count; i++) {
				int slot = Math.floorMod(from + i, count);
				if (slot != from && fits.test(slot)) return slot;
			}
		return -1;
	}
}
