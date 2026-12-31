package spdcoop.controller.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** What the buttons do right now, most useful first: the text of the row along the bottom of the screen. */
public final class PadTips {
	/** What the controller is busy with. */
	public enum Place { WINDOW, TABS, BAG, WHEEL, HEALING, RANGED, PUTTING, FALLEN, AIMING, PLACING, STEPPING, EXAMINING, PANE, CHOOSING, SLOT, CURSOR, WALKING }

	/** One or two buttons and what they do. {@code off}: nothing right now. */
	public record Tip(String label, List<PadAction> buttons, boolean off) {
		Tip(String label, PadAction... buttons) { this(label, List.of(buttons), false); }
	}

	/**
	 * Where the cursor is in the inventory.
	 *
	 * @param row on a quickslot, and not on a slot of the inventory itself
	 * @param item there is something in it
	 * @param quick what is there is in a quickslot
	 * @param fits it could go in one
	 * @param canWait waiting does something now
	 */
	public record Pane(boolean row, boolean item, boolean quick, boolean fits, boolean canWait) {
		public static final Pane NONE = new Pane(false, false, false, false, true);

		/** What the quickslot button would do. */
		private Tip swap() {
			return new Tip(row ? quick ? "Take out" : "Choose item" : "Quick slot on/off", List.of(PadAction.QUICKSWAP), !quick && !row && !fits);
		}
	}

	/** Only of use while somebody can be watched. */
	public static final String OTHERS = "Switch Player";

	private PadTips() {}

	/**
	 * @param foe an enemy is in sight
	 * @param near and within reach
	 * @param auto whether the hero attacks by itself, or null in turn-based play
	 * @param ability what the ability button does, or null
	 * @param pane for the inventory
	 * @param map what is on which button
	 */
	public static List<Tip> list(Place place, boolean foe, boolean near, Boolean auto, String ability, Pane pane, PadMap map) {
		List<Tip> out = new ArrayList<>();
		switch (place) {
			case WINDOW, TABS -> {
				out.add(new Tip("Select", PadAction.SELECT));
				out.add(new Tip("Back", PadAction.BACK));
				if (place == Place.TABS) out.add(new Tip("Tab", PadAction.BAG_LEFT, PadAction.BAG_RIGHT));
			}
			case BAG -> {
				out.add(new Tip("Select", PadAction.SELECT));
				out.add(pane.swap());
				out.add(new Tip("Section", PadAction.BAG_LEFT, PadAction.BAG_RIGHT));
				out.add(new Tip("Bag", PadAction.SLOT_LEFT, PadAction.SLOT_RIGHT));
				out.add(new Tip("Back", PadAction.BACK));
			}
			case PUTTING -> {
				out.add(new Tip("Put here", PadAction.SELECT));
				out.add(new Tip("Cancel", PadAction.BACK));
			}
			case PLACING -> { // time stands still until the hero is where they want to go
				out.add(new Tip("Walk", PadAction.MOVE_LEFT, PadAction.MOVE_RIGHT));
				out.add(new Tip("Go there", PadAction.SELECT));
				out.add(new Tip("Pick by hand", PadAction.CURSOR_LEFT, PadAction.CURSOR_RIGHT));
				out.add(new Tip("Cancel", PadAction.BACK));
			}
			case STEPPING -> {
				out.add(new Tip("Feint there", PadAction.MOVE_LEFT, PadAction.MOVE_RIGHT));
				out.add(new Tip("Cancel", PadAction.BACK));
			}
			case EXAMINING -> {
				out.add(new Tip("Examine", PadAction.SELECT));
				out.add(new Tip("Search now", PadAction.SEARCH));
				out.add(new Tip("Cancel", PadAction.BACK));
			}
			case WHEEL -> {
				out.add(new Tip("Use", PadAction.SELECT));
				out.add(new Tip("Replace", PadAction.ATTACK));
				out.add(new Tip("Back", PadAction.BACK));
			}
			case HEALING -> {
				out.add(new Tip("Use", PadAction.SELECT));
				out.add(new Tip("Set as quick heal", PadAction.ATTACK));
				out.add(new Tip("Cancel", PadAction.BACK));
			}
			case RANGED -> {
				out.add(new Tip("Aim", PadAction.SELECT));
				out.add(new Tip("Set as ranged item", PadAction.ATTACK));
				out.add(new Tip("Cancel", PadAction.BACK));
			}
			case FALLEN -> {
				out.add(new Tip(OTHERS, PadAction.HEAL, PadAction.RANGED));
				out.add(new Tip("Select", PadAction.SELECT));
				out.add(new Tip("Menu", PadAction.PAUSE));
			}
			case AIMING -> {
				if (map.same(PadAction.RANGED, PadAction.AIM_RANGED)) out.add(new Tip("Throw", PadAction.SELECT, PadAction.RANGED));
				else out.add(new Tip("Throw", PadAction.SELECT));
				if (foe) out.add(new Tip("Target", PadAction.MOVE_LEFT, PadAction.MOVE_RIGHT));
				out.add(new Tip("Aim by hand", PadAction.CURSOR_LEFT, PadAction.CURSOR_RIGHT));
				out.add(new Tip("Cancel", PadAction.BACK));
			}
			case PANE -> {
				out.add(new Tip(pane.row() && !pane.item() ? "Choose item" : "Use", PadAction.SELECT));
				out.add(pane.swap());
				out.add(new Tip("Section", PadAction.BAG_LEFT, PadAction.BAG_RIGHT));
				if (!pane.row()) out.add(new Tip("Bag", PadAction.SLOT_LEFT, PadAction.SLOT_RIGHT));
				out.add(new Tip("Search", PadAction.SEARCH));
				out.add(new Tip("Wait", List.of(PadAction.WAITING), !pane.canWait()));
				out.add(new Tip("Back", PadAction.BACK));
			}
			case CHOOSING -> {
				out.add(new Tip("Choose", PadAction.SELECT));
				out.add(new Tip("Section", PadAction.BAG_LEFT, PadAction.BAG_RIGHT));
				out.add(new Tip("Bag", PadAction.SLOT_LEFT, PadAction.SLOT_RIGHT));
				out.add(new Tip("Back", PadAction.BACK));
			}
			default -> {
				out.add(new Tip(switch (place) {
					case SLOT -> "Use";
					case CURSOR -> "Select";
					default -> near ? "Attack" : foe ? "Approach" : "Interact";
				}, PadAction.SELECT));
				if (place != Place.WALKING) out.add(new Tip("Back", PadAction.BACK));
				if (foe) out.add(new Tip("Attack", PadAction.ATTACK));
				String mode = auto == null ? null : auto ? "Set manual" : "Set auto";
				if (ability != null) out.add(new Tip(ability, PadAction.MODE));
				out.add(tip(map, "Ranged", PadAction.RANGED, "Choose", PadAction.CHOOSE_RANGED));
				out.add(tip(map, "Heal", PadAction.HEAL, "Choose", PadAction.CHOOSE_HEAL));
				out.add(new Tip("Quickslots", PadAction.SLOT_LEFT, PadAction.SLOT_RIGHT));
				out.add(tip(map, "Inventory", PadAction.INVENTORY, "Quick menu", PadAction.QUICK));
				out.add(new Tip("Search", PadAction.SEARCH));
				if (!map.same(PadAction.QUICK, PadAction.INVENTORY)) out.add(new Tip("Quick menu", PadAction.QUICK));
				out.add(tip(map, "Hero", PadAction.HERO, "Journal", PadAction.JOURNAL));
				out.add(mode != null ? tip(map, "Menu", PadAction.PAUSE, mode, PadAction.AUTO) : new Tip("Menu", PadAction.PAUSE));
			}
		}
		return out;
	}

	/** With what else its button does when it is held or double tapped. */
	private static Tip tip(PadMap map, String label, PadAction a, String more, PadAction second) { return new Tip(label + also(map, a, more, second), a); }

	/** What to add to the words for an action if another one is on the same button. */
	public static String also(PadMap map, PadAction a, String more, PadAction second) {
		return map.same(a, second) && map.kind(second) != map.kind(a) ? ", " + map.kind(second).title.toLowerCase(Locale.ROOT) + ": " + more : "";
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
