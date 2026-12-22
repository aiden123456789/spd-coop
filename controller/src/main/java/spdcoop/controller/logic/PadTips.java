package spdcoop.controller.logic;

import java.util.ArrayList;
import java.util.List;

/** What the buttons do right now, most useful first: the text of the row along the bottom of the screen. */
public final class PadTips {
	/** What the controller is busy with. */
	public enum Place { WINDOW, TABS, WHEEL, FALLEN, AIMING, PANE, CHOOSING, SLOT, CURSOR, WALKING }

	/** One or two buttons and what they do. */
	public record Tip(String label, List<PadAction> buttons) {
		Tip(String label, PadAction... buttons) { this(label, List.of(buttons)); }
	}

	private PadTips() {}

	/**
	 * @param foe an enemy is in sight
	 * @param near and within reach
	 * @param auto whether the hero attacks by itself, or null in turn-based play
	 */
	public static List<Tip> list(Place place, boolean foe, boolean near, Boolean auto) {
		List<Tip> out = new ArrayList<>();
		switch (place) {
			case WINDOW, TABS -> {
				out.add(new Tip("Select", PadAction.SELECT));
				out.add(new Tip("Back", PadAction.BACK));
				if (place == Place.TABS) out.add(new Tip("Tab", PadAction.BAG_LEFT, PadAction.BAG_RIGHT));
			}
			case WHEEL -> {
				out.add(new Tip("Use", PadAction.SELECT));
				out.add(new Tip("Replace", PadAction.ATTACK));
				out.add(new Tip("Back", PadAction.BACK));
			}
			case FALLEN -> {
				out.add(new Tip("Select", PadAction.SELECT));
				out.add(new Tip("Menu", PadAction.PAUSE));
			}
			case AIMING -> {
				out.add(new Tip("Fire", PadAction.SELECT));
				out.add(new Tip("Cancel", PadAction.BACK));
				if (foe) out.add(new Tip("Enemy", PadAction.TARGET_LEFT, PadAction.TARGET_RIGHT));
			}
			case PANE, CHOOSING -> {
				out.add(new Tip(place == Place.PANE ? "Use" : "Choose", PadAction.SELECT));
				out.add(new Tip("Back", PadAction.BACK));
				if (place == Place.PANE) out.add(new Tip("Quickslot / take off", PadAction.QUICKSWAP));
				out.add(new Tip("Bag", PadAction.BAG_LEFT, PadAction.BAG_RIGHT));
			}
			default -> {
				out.add(new Tip(switch (place) {
					case SLOT -> "Use";
					case CURSOR -> "Select";
					default -> near ? "Attack" : foe ? "Approach" : "Interact";
				}, PadAction.SELECT));
				if (place != Place.WALKING) out.add(new Tip("Back", PadAction.BACK));
				if (foe) {
					out.add(new Tip("Attack", PadAction.ATTACK));
					out.add(new Tip("Enemy", PadAction.TARGET_LEFT, PadAction.TARGET_RIGHT));
				}
				out.add(new Tip("Heal", PadAction.HEAL));
				out.add(new Tip("Quickslots", PadAction.SLOT_LEFT, PadAction.SLOT_RIGHT));
				out.add(new Tip("Inventory", PadAction.INVENTORY));
				out.add(new Tip("Search", PadAction.SEARCH));
				if (auto != null) out.add(new Tip(auto ? "Set manual" : "Set auto", PadAction.MODE));
				out.add(new Tip("Quick items", PadAction.QUICK));
				out.add(new Tip("Hero", PadAction.HERO));
				out.add(new Tip("Menu", PadAction.PAUSE));
			}
		}
		return out;
	}

	/** How many of these, from the first on, fit next to each other. */
	public static int fitting(List<Float> widths, float gap, float room) {
		float used = 0;
		for (int i = 0; i < widths.size(); i++) {
			used += widths.get(i) + (i > 0 ? gap : 0);
			if (used > room) return i;
		}
		return widths.size();
	}
}
