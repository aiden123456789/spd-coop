package spdcoop.base;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.watabou.utils.GameSettings;
import java.util.List;
import spdcoop.api.Junk;
import spdcoop.base.ui.SlotBar;

/**
 * A quickslot that has run out takes something of the same kind from the bag, unless another slot has some
 * already. When the item that was there before is back in the bag, it gets its slot again.
 *
 * <p>Only for weapons to throw, bombs and food. Any other potion or scroll does something else entirely.
 */
public final class Refill {
	private static final String SETTING = "spdcoop_refill_quickslots";
	private static final List<Class<? extends Item>> KINDS = List.of(MissileWeapon.class, Bomb.class, Food.class);

	private static Hero hero;
	private static boolean[] had = {};
	/** What each slot is really for, and what stands in for it. */
	private static Item[] usual = {}, standIn = {};

	private Refill() {}

	public static boolean on() { return GameSettings.getBoolean(SETTING, false); }
	public static void on(boolean on) { GameSettings.put(SETTING, on); }

	/** Called every frame, before anything can use a slot. */
	public static void frame() {
		Hero h = Dungeon.hero;
		if (h != hero || had.length != QuickSlot.SIZE) {
			hero = h;
			had = new boolean[QuickSlot.SIZE];
			usual = new Item[QuickSlot.SIZE];
			standIn = new Item[QuickSlot.SIZE];
		}
		if (h == null || !h.isAlive() || h.belongings.lostInventory()) return;
		for (int i = 0; i < Math.min(SlotBar.count(), had.length); i++) {
			if (had[i] && Dungeon.quickslot.isPlaceholder(i)) fill(i);
			back(i);
			had[i] = Dungeon.quickslot.isNonePlaceholder(i);
		}
	}

	/** Puts something of the kind in this slot, which has run out. False if there is nothing, or it is not wanted. */
	public static boolean fill(int slot) {
		if (!on() || slot >= usual.length || !Dungeon.quickslot.isPlaceholder(slot)) return false;
		Item ran = Dungeon.quickslot.getItem(slot);
		Class<? extends Item> kind = KINDS.stream().filter(k -> k.isInstance(ran)).findFirst().orElse(null);
		if (kind == null) return false;
		for (int i = 0; i < SlotBar.count(); i++) if (Dungeon.quickslot.isNonePlaceholder(i) && kind.isInstance(Dungeon.quickslot.getItem(i))) return false;
		Item best = null;
		for (Item i : Dungeon.hero.belongings.backpack) if (kind.isInstance(i) && fits(i) && (best == null || worth(i) > worth(best))) best = i;
		if (best == null) return false;
		if (standIn[slot] == null || usual[slot] == null) usual[slot] = ran;
		standIn[slot] = best;
		QuickSlotButton.set(slot, best);
		return true;
	}

	private static boolean fits(Item i) {
		return i.quantity() > 0 && !(i instanceof MysteryMeat) && !(i.cursed && i.cursedKnown) && !Junk.is(i) && i.defaultAction() != null;
	}

	/** Weapons the hero is strong enough for come first, and then the better ones. */
	private static int worth(Item i) {
		if (!(i instanceof MissileWeapon m)) return 0;
		return (m.STRReq() <= Dungeon.hero.STR() ? 100 : 0) + m.tier;
	}

	private static void back(int slot) {
		if (standIn[slot] == null) return;
		Item now = Dungeon.quickslot.getItem(slot);
		if (now != null && Dungeon.quickslot.isNonePlaceholder(slot) && now != standIn[slot]) { // the player has picked something else
			usual[slot] = standIn[slot] = null;
			return;
		}
		if (QuickSlotButton.targetingSlot == slot) return;
		for (Item i : Dungeon.hero.belongings.backpack) {
			if (i.quantity() <= 0 || !i.isSimilar(usual[slot]) || Dungeon.quickslot.contains(i)) continue;
			usual[slot] = standIn[slot] = null;
			QuickSlotButton.set(slot, i);
			return;
		}
	}
}
