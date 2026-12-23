package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import java.util.List;
import spdcoop.base.ui.SlotBar;
import spdcoop.controller.logic.NextSlot;

/** Items of one kind, of which the next is marked when one is used up. */
final class Alike {
	private static final List<Class<? extends Item>> KINDS = List.of(MissileWeapon.class, Bomb.class, Potion.class, Scroll.class,
			Runestone.class, Plant.Seed.class, Food.class);

	private Alike() {}

	/** Thrown or shot again and again. Not a wand: its charges are too few to spend by accident. */
	static boolean thrown(Item item) { return item instanceof MissileWeapon || item instanceof SpiritBow; }

	/** The slot to go on with when the item of this one is used up, or -1. */
	static int next(int slot) {
		Item ran = Dungeon.quickslot.getItem(slot);
		if (ran == null) return -1;
		Class<? extends Item> kind = KINDS.stream().filter(k -> k.isInstance(ran)).findFirst().orElse(null);
		return NextSlot.after(slot, SlotBar.count(), i -> is(i, ran.getClass()), i -> kind != null && is(i, kind));
	}

	private static boolean is(int slot, Class<?> kind) { return kind.isInstance(ItemWheel.usable(slot)); }
}
