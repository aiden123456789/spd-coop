package spdcoop.quickslots;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

/**
 * The game has no text for quickslots beyond six and would show its "no text found" sign for them.
 * The extra six are named here instead; every other key passes through to the game as it was.
 */
public final class QuickSlotLabels {
	private QuickSlotLabels() {}

	/** The text for {@code key}, which names a quickslot or is left to the game. */
	public static String get(Class<?> owner, String key, Object... args) {
		int slot = slot(key);
		return slot >= 6 ? "Quick Slot " + (slot + 1) : Messages.get(owner, key, args);
	}

	/** The quickslot the key is for, counted from 0, or -1 when it is not one of the numbered keys. */
	private static int slot(String key) {
		if (key == null || !key.startsWith("quickslot_")) return -1;
		try {
			return Integer.parseInt(key.substring("quickslot_".length())) - 1;
		} catch (NumberFormatException e) {
			return -1;
		}
	}
}