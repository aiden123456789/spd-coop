package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.watabou.utils.GameSettings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The item a player has put on the ability button in place of the usual. Each hero of each run has their own, and none to
 * begin with. A duelist cannot choose: without the button there is no other quick way to the ability of her weapon.
 *
 * <p>Buttons of a controller that have nothing else to do can each have an item as well, a duelist's too. Those go by their
 * name in the button map, and the ability button is {@link #ABILITY}.
 */
public final class AbilityChoice {
	/** Hero and item of the last runs, the newest at the end. */
	private static final String SETTING = "spdcoop_ability_items";
	private static final int KEPT = 48;
	public static final String ABILITY = "";
	/** The very items that were picked, by button. After a load, and in multiplayer after any news of it, there is another one of its class. */
	private static final Map<String, Item> picked = new HashMap<>();

	private AbilityChoice() {}

	public static boolean locked(Hero h) { return locked(h, ABILITY); }
	private static boolean locked(Hero h, String button) { return h == null || button.equals(ABILITY) && h.heroClass == HeroClass.DUELIST; }

	/** Whether they have put something on it, even if none of that is left. */
	public static boolean made(Hero h) { return made(h, ABILITY); }
	public static boolean made(Hero h, String button) { return !name(h, button).isEmpty(); }

	/** What they have put on it, or null if there is nothing or none of it left. */
	public static Item item(Hero h) { return item(h, ABILITY); }

	public static Item item(Hero h, String button) {
		String name = name(h, button);
		if (name.isEmpty()) return null;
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
		if (locked(h, button)) return;
		picked.put(button, item);
		List<String> all = all();
		all.removeIf(s -> s.startsWith(key(h, button)));
		if (item != null) all.add(key(h, button) + item.getClass().getName());
		GameSettings.put(SETTING, String.join(";", all.subList(Math.max(0, all.size() - KEPT), all.size())));
	}

	/** The buttons besides the ability button that this hero has something on. */
	public static List<String> buttons(Hero h) {
		if (h == null || h.heroClass == null) return List.of();
		String start = Dungeon.seed + " " + h.heroClass + "@";
		return all().stream().filter(s -> s.startsWith(start)).map(s -> s.substring(start.length(), s.lastIndexOf(' '))).sorted().toList();
	}

	private static String name(Hero h, String button) {
		if (locked(h, button) || h.heroClass == null) return "";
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
