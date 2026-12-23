package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTradeItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import spdcoop.api.Junk;
import spdcoop.realtime.mixin.WindowSize;

/** Items marked as junk: they go to the end of the bag, and a shop takes them all at once. */
public final class Marks {
	/** An action like the game's own, so that it is a button of the item and travels to a host by itself. */
	public static final String ACTION = "SPDCOOP_JUNK";
	private static final int GAP = 2, ROW = 18;

	/** The game's own order by kind, with junk last. In a kind the better things come first. */
	public static final Comparator<Item> ORDER = Comparator.<Item, Boolean>comparing(Junk::is)
			.thenComparingInt(Generator.Category::order)
			.thenComparingInt(i -> -tier(i))
			.thenComparingInt(i -> i.levelKnown ? -i.level() : 0)
			.thenComparing(i -> i.getClass().getName());

	private Marks() {}

	private static int tier(Item i) {
		return i instanceof MeleeWeapon w ? w.tier : i instanceof MissileWeapon m ? m.tier : i instanceof Armor a ? a.tier : 0;
	}

	/** Whether a shop would take it, and the hero is not wearing it. */
	public static boolean can(Hero h, Item i) {
		return !(i instanceof Bag) && h != null && h.belongings.backpack.contains(i) && !i.isEquipped(h) && Shopkeeper.canSell(i);
	}

	public static void toggle(Hero h, Item i) {
		if (!Junk.is(i) && !can(h, i)) return;
		((Junk) i).spdcoop$junk(!Junk.is(i));
		sort(h.belongings.backpack);
		Item.updateQuickslot();
	}

	private static void sort(Bag b) {
		b.items.sort(ORDER);
		for (Item i : b.items) if (i instanceof Bag inner) sort(inner);
	}

	/** Everything the hero has marked that can be sold now. */
	public static List<Item> junk(Hero h) {
		List<Item> out = new ArrayList<>();
		for (Item i : h.belongings.backpack) if (Junk.is(i) && can(h, i)) out.add(i);
		return out;
	}

	/** Adds "Sell All Junk" under the rows of a shopkeeper's menu, if there is any. */
	public static Window addButton(Window menu, Shopkeeper keeper) {
		List<Item> all = junk(Dungeon.hero);
		if (all.isEmpty()) return menu;
		int width = ((WindowSize) menu).spdcoop$width(), height = ((WindowSize) menu).spdcoop$height();
		RedButton sell = new RedButton("Sell All Junk: " + things(all.size()) + ", " + worth(all) + " gold") {
			@Override
			protected void onClick() {
				menu.hide();
				sell(Dungeon.hero, keeper);
			}
		};
		menu.add(sell);
		sell.setRect(0, height + GAP, width, ROW);
		menu.resize(width, height + GAP + ROW);
		return menu;
	}

	/** Sells what is marked now, whatever the button said. The keeper still has the last few to buy back. */
	public static int sell(Hero h, Shopkeeper keeper) {
		if (h == null || !h.isAlive()) return 0;
		List<Item> all = junk(h);
		if (all.isEmpty()) return 0;
		int gold = worth(all);
		for (Item i : all) {
			((Junk) i).spdcoop$junk(false);
			WndTradeItem.sell(i, keeper);
		}
		GLog.i("Sold %s for %d gold.", things(all.size()), gold);
		return gold;
	}

	private static int worth(List<Item> all) { return all.stream().mapToInt(Item::value).sum(); }

	private static String things(int n) { return n == 1 ? "1 item" : n + " items"; }
}
