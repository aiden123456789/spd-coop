package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;

/** The item that only the hero's own class begins with and can use whenever they like. */
public final class ClassItem {
	private ClassItem() {}

	/** Null for warriors, who have none, and for whoever has lost it. For a duelist it is the weapon she holds, which has her ability. */
	public static Item of(Hero h) {
		if (h == null || h.heroClass == null) return null;
		if (h.heroClass == HeroClass.DUELIST) return ability(h.belongings.weapon()) ? h.belongings.weapon() : ability(h.belongings.secondWep()) ? h.belongings.secondWep() : null;
		Class<? extends Item> type = switch (h.heroClass) {
			case ROGUE -> CloakOfShadows.class;
			case CLERIC -> HolyTome.class;
			case MAGE -> MagesStaff.class;
			case HUNTRESS -> SpiritBow.class;
			default -> null;
		};
		if (type == null) return null;
		for (Item i : h.belongings) if (type.isInstance(i) && (!h.belongings.lostInventory() || i.keptThroughLostInventory())) return i;
		return null;
	}

	/** Whether using this item is using the ability of a weapon. The mage's staff has none. */
	private static boolean ability(Item i) { return i instanceof MeleeWeapon && MeleeWeapon.AC_ABILITY.equals(i.defaultAction()); }

	/** What the ability button uses: the player's {@link AbilityChoice}, or else the item of the class. */
	public static Item onButton(Hero h) { return onButton(h, AbilityChoice.ABILITY); }

	/** The same for any other button, which has nothing on it until the player puts something there. */
	public static Item onButton(Hero h, String button) {
		return AbilityChoice.made(h, button) || !button.equals(AbilityChoice.ABILITY) ? AbilityChoice.item(h, button) : of(h);
	}

	/** Whether using it asks where to. */
	public static boolean aimed(Item i) {
		if (i instanceof AbilitySlot) return false; // it asks by itself, if at all
		if (ability(i)) return !Range.held(i) && ((MeleeWeapon) i).targetingPrompt() != null && Dungeon.hero.heroClass == HeroClass.DUELIST;
		return i.usesTargeting || Item.AC_THROW.equals(i.defaultAction());
	}

	/** Whether what is aimed is meant for enemies. Healing darts and wards are not, and neither is a dagger's leap. */
	public static boolean atEnemies(Item i) { return ability(i) ? ((MeleeWeapon) i).useTargeting() : i.usesTargeting || i instanceof Potion; }
}
