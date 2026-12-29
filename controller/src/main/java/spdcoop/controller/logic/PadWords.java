package spdcoop.controller.logic;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** What every button does in each place, for the picture of the controller: whatever the player has set, and not a fixed text. */
public final class PadWords {
	/** Places where the buttons do different things. */
	public enum Page {
		DUNGEON("Dungeon"), AIMING("Aiming"), INVENTORY("Inventory"), WHEELS("Wheels");

		public final String title;
		Page(String title) { this.title = title; }
	}

	/** The settings that change what buttons do. The first two: only that moves through the inventory, and the other walks. {@code chat}: there is a mod to play with others. */
	public record Rules(boolean dpadOnly, boolean stickOnly, boolean chat) {}

	/**
	 * One line of a label.
	 *
	 * @param extra what the button does besides, or when it is held
	 * @param action what it belongs to, and {@code place} which of its buttons this is
	 * @param changed the player has given it this button
	 */
	public record Line(String text, boolean extra, PadAction action, int place, boolean changed) {}

	private static final String[] WAYS = {"up", "down", "left", "right"};

	private PadWords() {}

	/** What an action does there, and then what letting go of its button does. Empty if it does nothing. */
	static List<String> of(Page page, PadAction a, Rules r) {
		boolean dungeon = page == Page.DUNGEON;
		if (page == Page.WHEELS) return switch (a) {
			case SELECT -> List.of("Use");
			case BACK, PAUSE -> List.of("Cancel");
			case ATTACK -> List.of("Replace, or make first");
			case CHOOSE_HEAL -> List.of("Healing wheel", "let go: Use");
			case CHOOSE_RANGED -> List.of("Ranged wheel", "let go: Aim");
			case QUICK -> List.of("Quick menu", "let go: Use");
			case MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT, CURSOR_UP, CURSOR_DOWN, CURSOR_LEFT, CURSOR_RIGHT -> List.of("Point at an item");
			default -> List.of();
		};
		if (a == PadAction.PAUSE) return List.of("Pause");
		if (a == PadAction.AUTO) return List.of("Auto / Manual");
		if (page == Page.INVENTORY) return switch (a) {
			case SELECT -> List.of("Use");
			case BACK -> List.of("Back");
			case INVENTORY -> List.of("Close");
			case SLOT_LEFT -> List.of("Previous bag");
			case SLOT_RIGHT -> List.of("Next bag");
			case BAG_LEFT -> List.of("Previous section");
			case BAG_RIGHT -> List.of("Next section");
			case QUICKSWAP -> List.of("Quick slot on / off");
			case SEARCH -> List.of("Examine");
			case WAITING -> List.of("Wait");
			case RESTING -> List.of("Rest");
			case MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT -> List.of("Move");
			case CURSOR_UP, CURSOR_DOWN, CURSOR_LEFT, CURSOR_RIGHT -> List.of("Cursor");
			default -> List.of();
		};
		if (a.extra()) return dungeon ? List.of(a.title) : List.of();
		if (a.with() != null && a.with().extra()) return dungeon ? List.of(a == a.with().chooses() ? "Choose" : "Auto-aim") : List.of();
		return switch (a) {
			case SELECT -> List.of(dungeon ? "Select, pick up" : "Throw");
			case BACK -> List.of(dungeon ? "Back" : "Cancel");
			case CHAT -> dungeon && r.chat() ? List.of(a.title) : List.of();
			case SLOT_LEFT -> List.of("Previous quickslot");
			case SLOT_RIGHT -> List.of("Next quickslot");
			case INVENTORY -> List.of("Inventory");
			case HERO -> List.of("Hero and talents");
			case SEARCH -> List.of("Search");
			case ATTACK -> dungeon ? List.of("Attack") : List.of();
			case HEAL -> List.of("Heal");
			case RANGED -> List.of(dungeon ? "Ranged" : "Throw");
			case CHOOSE_HEAL, CHOOSE_RANGED, CHOOSE_ABILITY -> dungeon ? List.of("Choose") : List.of();
			case AIM_RANGED, AIM_ABILITY -> dungeon ? List.of("Auto-aim") : List.of();
			case MODE -> List.of("Ability");
			case QUICK, JOURNAL, ZOOM_IN, ZOOM_OUT -> List.of(a.title);
			case MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT -> List.of(dungeon ? "Walk" : "Enemy that way");
			case CURSOR_UP, CURSOR_DOWN, CURSOR_LEFT, CURSOR_RIGHT -> List.of(dungeon ? "Cursor" : "Aim by hand");
			default -> List.of();
		};
	}

	/** Everything a button, a stick or the D-pad does there. {@code key} is as in {@link PadArt#spots}. */
	public static List<Line> label(Page page, String key, PadMap map, boolean known, Rules rules) {
		List<Line> out = new ArrayList<>();
		switch (key) {
			case PadArt.LEFT -> stick(out, page, map, known, rules, "a0", "a1", "b7");
			case PadArt.RIGHT -> stick(out, page, map, known, rules, "a2", "a3", "b8");
			case PadArt.PAD -> {
				add(out, page, map, known, rules, List.of("b11", "b12", "b13", "b14"), "");
				if (page == Page.INVENTORY && rules.stickOnly()) walks(out, 0);
			}
			default -> add(out, page, map, known, rules, List.of(key), "");
		}
		return out;
	}

	private static void stick(List<Line> out, Page page, PadMap map, boolean known, Rules rules, String across, String down, String press) {
		// The left stick walks while only the D-pad goes through the inventory.
		boolean walks = page == Page.INVENTORY && rules.dpadOnly();
		int before = out.size();
		add(out, page, map, known, rules, List.of(down + "-", down + "+", across + "-", across + "+"), "");
		if (walks) walks(out, before);
		add(out, page, map, known, rules, List.of(press), "press: ");
	}

	/** What would move through the inventory walks instead. */
	private static void walks(List<Line> out, int from) {
		for (int i = from; i < out.size(); i++) {
			Line l = out.get(i);
			if (l.text().equals("Move")) out.set(i, new Line("Walk", l.extra(), l.action(), l.place(), l.changed()));
		}
	}

	private static void add(List<Line> out, Page page, PadMap map, boolean known, Rules rules, List<String> inputs, String how) {
		Set<String> said = new LinkedHashSet<>();
		// What the whole stick or D-pad is for comes first, then what the player has put on one direction of it.
		for (boolean whole : new boolean[] {true, false}) for (String input : inputs) for (PadAction.Kind kind : PadAction.Kind.values()) for (PadAction a : map.on(input, kind, known)) {
			List<String> words = of(page, a, rules);
			if (words.isEmpty() || whole != (a.page == PadAction.Page.STICKS)) continue;
			// Holding a stick can only mean pressing it in.
			String first = kind != PadAction.Kind.PRESS && inputs.size() == 1 ? "" : whole || inputs.size() == 1 ? how : WAYS[inputs.indexOf(input)] + ": ";
			// On a button of its own "Choose" would not say what.
			String says = a.with() != null && !map.same(a, a.with()) && List.of("Choose", "Auto-aim").contains(words.get(0)) ? a.title : words.get(0);
			String does = first + (map.kind(a) == PadAction.Kind.PRESS ? "" : map.kind(a).title.toLowerCase(Locale.ROOT) + ": ") + says;
			for (int place = 0; place < map.kind(a).inputs; place++) {
				String its = map.input(a, place);
				if (its.isEmpty() || !input.equals(plain(its, known, null)) || !said.add(does)) continue;
				boolean changed = !a.defaults(known).contains(its) || map.kind(a) != a.usual;
				for (int i = 0; i < words.size(); i++) out.add(new Line(i == 0 ? does : words.get(i), i > 0 || !how.isEmpty() || map.kind(a) != PadAction.Kind.PRESS, a, place, changed));
			}
		}
	}

	/** An input as it is called on a controller that SDL knows. For any other it is a guess, or "". */
	public static String plain(String input, boolean known, PadNames.Family family) {
		String g = known ? input : PadNames.guess(input, family);
		return g == null ? "" : g;
	}
}
