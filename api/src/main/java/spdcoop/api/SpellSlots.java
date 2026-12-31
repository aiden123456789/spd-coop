package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWard;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.watabou.utils.GameSettings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Which quickslots hold a single spell, or an ability. Each hero of each run has their own, kept in the settings of this window like the item on
 * the ability button. Neither a save nor a host knows of them, so {@link #frame} puts them back whenever the slots were filled anew.
 */
public final class SpellSlots {
	private static final String SETTING = "spdcoop_spell_slots";
	private static final int KEPT = 96;

	/** Shows the pages of a tome, to pick what goes into a slot. Set by the mod that has the window. */
	public interface Pages { void show(int slot, Item tome); }
	public static Pages pages;
	private static final Map<String, Item> made = new HashMap<>();
	/** What the setting was read as, and for whom. */
	private static String read;
	private static String whose;
	private static Map<Integer, Item> now = Map.of();
	/** The run whose cleric has set out already, so that the setting need not be read again. */
	private static String began;
	/** What a champion had in her hands, to see when she trades them. */
	private static MeleeWeapon first, second;

	private SpellSlots() {}

	/** Puts this spell into a quickslot. It leaves any other. */
	public static void put(int slot, ClericSpell spell) { put(slot, spell.getClass().getSimpleName()); }
	/** The same for an ability. */
	public static void put(int slot, KitSlot what) { put(slot, what.id()); }

	private static void put(int slot, String name) {
		List<String> all = all();
		all.removeIf(s -> s.startsWith(key(slot)) || s.startsWith(run()) && s.endsWith("=" + name));
		all.add(key(slot) + name);
		write(all);
		for (int i = 0; i < QuickSlot.SIZE; i++) if (Dungeon.quickslot.getItem(i) instanceof KitSlot s && s.id().equals(name)) Dungeon.quickslot.clearSlot(i);
		Dungeon.quickslot.clearSlot(slot);
		frame();
		Item.updateQuickslot();
	}

	/** Something else goes into this slot, or nothing. */
	public static void forget(int slot) {
		if (Dungeon.hero == null) return;
		List<String> all = all();
		if (all.removeIf(s -> s.startsWith(key(slot)))) write(all);
	}

	/** Called every frame. */
	public static void frame() {
		Hero h = Dungeon.hero;
		if (h == null || h.heroClass == null) return;
		begin(h);
		trades(h);
		Map<Integer, Item> want = wanted();
		boolean changed = false;
		for (int i = 0; i < QuickSlot.SIZE; i++) {
			Item s = want.get(i);
			Item there = Dungeon.quickslot.getItem(i);
			if (s instanceof KitSlot k) {
				if (!k.has(h)) s = null; // it may come back
				else changed |= k.changed(h);
			}
			if (s == null ? !(there instanceof KitSlot) : there == s) continue;
			if (s == null) Dungeon.quickslot.clearSlot(i);
			else Dungeon.quickslot.setSlot(i, s);
			changed = true;
		}
		if (changed) Item.updateQuickslot();
	}

	/**
	 * A cleric who sets out has the three spells they begin with in the first slots, and not the book, which is where the game puts it.
	 * What else was there moves on to the next free slot. Whatever the player does with the slots afterwards stays.
	 */
	private static void begin(Hero h) {
		if (h.lvl > 1 || run().equals(began)) return;
		if (h.heroClass == HeroClass.DUELIST) weapon(h);
		if (h.heroClass != HeroClass.CLERIC) return;
		HolyTome tome = SpellSlot.tome(h);
		if (tome == null) return; // in a network game the bag may still be on its way
		began = run();
		List<String> all = all();
		if (all.stream().anyMatch(s -> s.startsWith(began))) return;
		all.add(began + "start=" + tome.getClass().getSimpleName());
		write(all);
		int at = Dungeon.quickslot.getSlot(tome);
		if (at < 0) return; // somebody has changed it already
		Dungeon.quickslot.clearSlot(at);
		List<ClericSpell> first = List.of(GuidingLight.INSTANCE, HolyWeapon.INSTANCE, HolyWard.INSTANCE);
		List<Item> others = new ArrayList<>();
		for (int i = 0; i < first.size(); i++) {
			Item there = Dungeon.quickslot.getItem(i);
			if (there != null && !(there instanceof KitSlot)) others.add(there);
			put(i, first.get(i));
		}
		for (int i = first.size(); i < QuickSlot.SIZE && !others.isEmpty(); i++) if (Dungeon.quickslot.getItem(i) == null) Dungeon.quickslot.setSlot(i, others.remove(0));
		Item.updateQuickslot();
	}

	/** A champion who trades her weapons finds each of them in the slot where it was, and only which one she strikes with is new. */
	private static void trades(Hero h) {
		MeleeWeapon a = h.belongings.weapon instanceof MeleeWeapon w ? w : null, b = h.belongings.secondWep instanceof MeleeWeapon w ? w : null;
		boolean traded = h.subClass == HeroSubClass.CHAMPION && (a != null || b != null) && same(a, second) && same(b, first) && !same(a, b);
		first = a;
		second = b;
		if (!traded) return;
		List<String> all = all(), now = new ArrayList<>();
		for (String s : all) {
			int at = s.indexOf('=') + 1;
			now.add(s.startsWith(run()) ? s.substring(0, at) + AbilitySlot.traded(s.substring(at)) : s);
		}
		if (!now.equals(all)) write(now);
	}

	/** In a network game there is another object after any news of it. */
	private static boolean same(MeleeWeapon a, MeleeWeapon b) { return a == b || a != null && b != null && a.getClass() == b.getClass() && a.trueLevel() == b.trueLevel(); }

	/** A duelist who sets out has her weapon in a slot. It is for whatever weapon she takes in hand later as well. */
	private static void weapon(Hero h) {
		int at = h.belongings.weapon == null ? -1 : Dungeon.quickslot.getSlot(h.belongings.weapon);
		AbilitySlot hers = at < 0 ? null : AbilitySlot.of(h, h.belongings.weapon);
		if (hers == null) return;
		began = run();
		if (all().stream().noneMatch(s -> s.startsWith(began))) put(at, hers);
	}

	private static Map<Integer, Item> wanted() {
		String setting = GameSettings.getString(SETTING, "", 12000), run = run();
		if (setting.equals(read) && run.equals(whose)) return now;
		read = setting;
		whose = run;
		now = new HashMap<>();
		for (String s : all()) {
			if (!s.startsWith(run)) continue;
			int at = s.indexOf('=');
			try {
				Item what = made.computeIfAbsent(s.substring(at + 1), SpellSlots::named);
				if (what != null) now.put(Integer.parseInt(s.substring(run.length(), at)), what);
			} catch (RuntimeException e) {
				// not one of ours
			}
		}
		return now;
	}

	private static Item named(String id) {
		ClericSpell spell = SpellKind.named(id);
		return spell != null ? new SpellSlot(spell) : AbilitySlot.named(id);
	}

	/** Whether this hero has spells to put there at all. */
	public static boolean reads(Hero h) { return pages != null && h != null && h.heroClass == HeroClass.CLERIC && SpellKind.tier(h, ClericSpell.getAllSpells().get(0)) > 0; }

	private static String run() { return Dungeon.seed + " " + Dungeon.hero.heroClass + " "; }
	private static String key(int slot) { return run() + slot + "="; }

	private static List<String> all() {
		String s = GameSettings.getString(SETTING, "", 12000);
		return new ArrayList<>(s.isEmpty() ? List.of() : Arrays.asList(s.split(";")));
	}

	private static void write(List<String> all) { GameSettings.put(SETTING, String.join(";", all.subList(Math.max(0, all.size() - KEPT), all.size()))); }
}
