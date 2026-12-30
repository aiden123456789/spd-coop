package spdcoop.server;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What whoever runs a game can change about playing together. Each of these is the online version's way unless
 * they choose otherwise. {@code docs/07-multiplayer-scaling.md} says what they do, and what else grows with the party.
 *
 * @param fast enemies come back within seconds once two heroes play, rather than after 50 turns
 * @param bosses how much more the five bosses can take for each hero past the first
 * @param open the dungeon refills and never ends for lack of heroes: items, chests and bosses come back
 */
public record Rules(boolean fast, Bosses bosses, boolean open) {
	/** How much more health it is as if a boss had for each hero past the first, as a share of the usual. */
	public enum Bosses {
		NORMAL(0), PARTY(0.5f), DOUBLE(1);

		public final float each;

		Bosses(float each) { this.each = each; }
	}

	/** Holds the rules of a new game, as "respawns=fast,bosses=party". */
	public static final String PROPERTY = "spdcoop.rules";
	public static final Rules USUAL = new Rules(true, Bosses.NORMAL, false);
	/** Those of the game that this process runs. */
	private static volatile Rules now = USUAL;

	public static Rules now() { return now; }
	public static void use(Rules r) { now = r; }

	/** Reads what {@link #toString} writes. What is not there, or makes no sense, stays as usual. */
	public static Rules parse(String text) {
		boolean fast = USUAL.fast, open = USUAL.open;
		Bosses bosses = USUAL.bosses;
		for (String part : (text == null ? "" : text).toLowerCase(Locale.ROOT).split(",")) {
			switch (part.strip()) {
				case "respawns=fast" -> fast = true;
				case "respawns=normal" -> fast = false;
				case "bosses=normal" -> bosses = Bosses.NORMAL;
				case "bosses=party" -> bosses = Bosses.PARTY;
				case "bosses=double" -> bosses = Bosses.DOUBLE;
				case "public=yes" -> open = true;
				case "public=no" -> open = false;
				default -> { }
			}
		}
		return new Rules(fast, bosses, open);
	}

	@Override public String toString() {
		return "respawns=" + (fast ? "fast" : "normal")
				+ ",bosses=" + bosses.name().toLowerCase(Locale.ROOT) + ",public=" + (open ? "yes" : "no");
	}

	/** What is not as usual, for players to read. */
	public List<String> words() {
		List<String> out = new ArrayList<>();
		if (open) out.add("a public dungeon, where items, chests and bosses come back");
		if (!fast) out.add("enemies come back as slowly as alone");
		if (bosses != Bosses.NORMAL) out.add("bosses " + Math.round(100 * bosses.each) + "% tougher for each hero past the first");
		return out;
	}
}
