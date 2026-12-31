package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.watabou.utils.GameSettings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The item a player has put on the ability button in place of the usual. Each hero of each run has their own, and none to
 * begin with. A duelist's button uses the ability of the weapon she holds until she puts something else there.
 *
 * <p>The extra abilities of a controller can each have an item as well. Those go by a name of their own, and the ability
 * button is {@link #ABILITY}. In place of an item a button can have the ability of the hero's subclass.
 */
public final class AbilityChoice {
	/** Hero and item of the last runs, the newest at the end. */
	private static final String SETTING = "spdcoop_ability_items";
	private static final int KEPT = 48;
	public static final String ABILITY = "";
	/** The very items that were picked, by button. After a load, and in multiplayer after any news of it, there is another one of its class. */
	private static final Map<String, Item> picked = new HashMap<>();
	private static final Map<String, AbilitySlot> parts = new HashMap<>();

	private AbilityChoice() {}

	/** Stands for the ability of the subclass. */
	private static final String OWN = "*";

	/** Whether the ability of the subclass has been put on it. */
	public static boolean own(Hero h, String button) { return name(h, button).equals(OWN); }
	/** Stand for the weapon a duelist holds, whichever that is, and for a champion's second one. */
	private static final String FIRST = "*1", SECOND = "*2";

	public static void chooseOwn(Hero h, String button) { put(h, button, OWN); }

	/** Puts one part of that ability on it. */
	public static void choosePart(Hero h, String button, AbilitySlot part) { put(h, button, part.id()); }

	/** Whether this ability, or this part of it, is on the button. */
	public static boolean there(Hero h, String button, AbilitySlot what) { return name(h, button).equals(what.whole() ? OWN : what.id()); }

	/** Whether they have put something on it, even if none of that is left. */
	public static boolean made(Hero h) { return made(h, ABILITY); }
	public static boolean made(Hero h, String button) { return !name(h, button).isEmpty(); }

	/** What they have put on it, or null if there is nothing or none of it left. */
	public static Item item(Hero h) { return item(h, ABILITY); }

	public static Item item(Hero h, String button) {
		String name = name(h, button);
		if (name.isEmpty() || name.equals(OWN)) return null;
		if (name.equals(FIRST)) return h.belongings.weapon();
		if (name.equals(SECOND)) return h.belongings.secondWep();
		AbilitySlot part = parts.computeIfAbsent(name, AbilitySlot::named);
		if (part != null) {
			if (!part.has(h)) return null;
			part.changed(h);
			return part;
		}
		Item found = null;
		for (Item i : h.belongings) {
			if (!i.getClass().getName().equals(name) || i.quantity() <= 0 || h.belongings.lostInventory() && !i.keptThroughLostInventory()) continue;
			if (i == picked.get(button)) return i;
			if (found == null) found = i;
		}
		return found;
	}

	/** Null for the usual. */
	public static void choose(Hero h, Item item) { choose(h, ABILITY, item); }

	public static void choose(Hero h, String button, Item item) {
		picked.put(button, item);
		boolean hers = h != null && h.heroClass == HeroClass.DUELIST && item != null;
		put(h, button, item == null ? null : hers && item == h.belongings.weapon() ? FIRST : hers && item == h.belongings.secondWep() ? SECOND : item.getClass().getName());
	}

	private static void put(Hero h, String button, String what) {
		if (h == null) return;
		List<String> all = all();
		all.removeIf(s -> s.startsWith(key(h, button)));
		if (what != null) all.add(key(h, button) + what);
		GameSettings.put(SETTING, String.join(";", all.subList(Math.max(0, all.size() - KEPT), all.size())));
	}

	private static String name(Hero h, String button) {
		if (h == null || h.heroClass == null) return "";
		String key = key(h, button);
		for (String s : all()) if (s.startsWith(key)) return s.substring(key.length());
		return "";
	}

	private static String key(Hero h, String button) { return Dungeon.seed + " " + h.heroClass + (button.equals(ABILITY) ? " " : "@" + button + " "); }

	private static List<String> all() {
		String s = GameSettings.getString(SETTING, "", 6000);
		return new ArrayList<>(s.isEmpty() ? List.of() : Arrays.asList(s.split(";")));
	}
}
