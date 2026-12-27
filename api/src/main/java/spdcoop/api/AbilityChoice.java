package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.watabou.utils.GameSettings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The item a player has put on the ability button in place of the usual. Each hero of each run has their own, and none to
 * begin with. A duelist cannot choose: without the button there is no other quick way to the ability of her weapon.
 */
public final class AbilityChoice {
	/** Hero and item of the last runs, the newest at the end. */
	private static final String SETTING = "spdcoop_ability_items";
	private static final int KEPT = 24;
	/** The very item that was picked. After a load, and in multiplayer after any news of it, there is another one of its class. */
	private static Item picked;

	private AbilityChoice() {}

	public static boolean locked(Hero h) { return h == null || h.heroClass == HeroClass.DUELIST; }

	/** Whether they have put something on it, even if none of that is left. */
	public static boolean made(Hero h) { return !name(h).isEmpty(); }

	/** What they have put on it, or null if there is nothing or none of it left. */
	public static Item item(Hero h) {
		String name = name(h);
		if (name.isEmpty()) return null;
		Item found = null;
		for (Item i : h.belongings) {
			if (!i.getClass().getName().equals(name) || i.quantity() <= 0 || h.belongings.lostInventory() && !i.keptThroughLostInventory()) continue;
			if (i == picked) return i;
			if (found == null) found = i;
		}
		return found;
	}

	/** Null for the usual. */
	public static void choose(Hero h, Item item) {
		if (locked(h)) return;
		picked = item;
		List<String> all = all();
		all.removeIf(s -> s.startsWith(key(h)));
		if (item != null) all.add(key(h) + item.getClass().getName());
		GameSettings.put(SETTING, String.join(";", all.subList(Math.max(0, all.size() - KEPT), all.size())));
	}

	private static String name(Hero h) {
		if (locked(h) || h.heroClass == null) return "";
		String key = key(h);
		for (String s : all()) if (s.startsWith(key)) return s.substring(key.length());
		return "";
	}

	private static String key(Hero h) { return Dungeon.seed + " " + h.heroClass + " "; }

	private static List<String> all() {
		String s = GameSettings.getString(SETTING, "", 6000);
		return new ArrayList<>(s.isEmpty() ? List.of() : Arrays.asList(s.split(";")));
	}
}
