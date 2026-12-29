package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalMimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EbonyMimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.LiquidMetal;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.DocumentPage;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.Guidebook;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.RemainsItem;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.watabou.utils.Random;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import spdcoop.server.headless.mixin.DropCellAccess;

/**
 * How finds grow in number with the party: as many as in solo play for one living hero, and one and a
 * quarter times as many again for each one more, up to five. So everybody finds as much as alone and a
 * bit more. Weapons and armor never grow, and neither does what is of use only once, like keys and what
 * a quest is about. {@code docs/01-gameplay.md} explains the rule.
 */
public final class PartyLoot {
	/** Heroes past this many add nothing. */
	private static final int MOST = 5;
	/** What each hero past the first adds: a share for that hero, and a quarter more for the party to split. */
	private static final float NEED = 1.25f;
	/** Keeps a floor's extras apart from the numbers the floor itself was made with. */
	private static final long SALT = 0x5041525459L;

	private PartyLoot() {}

	/** How many to add to {@code usual}. A part left over is a chance of one more. */
	public static int extra(int usual, int living) {
		float more = usual * NEED * (Math.max(1, Math.min(MOST, living)) - 1);
		int sure = (int) more;
		return more > sure && Random.Float() < more - sure ? sure + 1 : sure;
	}

	/** Whether there is more of this for a party at all. */
	public static boolean grows(Item i) {
		if (i instanceof Weapon || i instanceof Armor) return false;
		if (i instanceof Key || i instanceof Bag || i instanceof DocumentPage || i instanceof Guidebook || i instanceof RemainsItem) return false;
		// Quest items, and what bosses leave: there is a rule for each of those where it matters.
		if (i.getClass().getPackage() == Pickaxe.class.getPackage() || i instanceof TengusMask || i instanceof KingsCrown || i instanceof Amulet) return false;
		return !(i instanceof LostBackpack || i instanceof BrokenSeal || i instanceof Waterskin || i instanceof DriedRose.Petal);
	}

	/** What this counts as. The extras of a kind are any of that kind, but for those that must stay what they are. */
	public static Class<?> kind(Item i) {
		for (Class<?> k : new Class<?>[] {PotionOfHealing.class, PotionOfStrength.class, ScrollOfUpgrade.class, StoneOfEnchantment.class,
				Potion.class, Scroll.class, Food.class, Plant.Seed.class, Runestone.class, Bomb.class, Wand.class, Ring.class, Artifact.class})
			if (k.isInstance(i)) return k;
		return i.getClass();
	}

	/** One more of a kind. It leaves the game's own supply alone, so later floors do not change. */
	@SuppressWarnings("unchecked")
	private static Item another(Class<?> kind) {
		if (kind == Potion.class) return Generator.randomUsingDefaults(Generator.Category.POTION);
		if (kind == Scroll.class) return Generator.randomUsingDefaults(Generator.Category.SCROLL);
		if (kind == Food.class) return Generator.randomUsingDefaults(Generator.Category.FOOD);
		if (kind == Plant.Seed.class) return Generator.randomUsingDefaults(Generator.Category.SEED);
		if (kind == Runestone.class) return Generator.randomUsingDefaults(Generator.Category.STONE);
		if (kind == Wand.class) return Generator.randomUsingDefaults(Generator.Category.WAND);
		if (kind == Ring.class) return Generator.randomUsingDefaults(Generator.Category.RING);
		if (kind == Artifact.class) { // the game's own way would take it out of the supply
			Generator.Category all = Generator.Category.ARTIFACT;
			return Generator.random((Class<? extends Item>) all.classes[Random.chances(all.defaultProbs)]);
		}
		return Generator.random((Class<? extends Item>) kind);
	}

	/** What comes in piles, and is worth nothing more one by one. */
	private static boolean piles(Class<?> kind) { return kind == Gold.class || kind == EnergyCrystal.class || kind == LiquidMetal.class; }

	private static Item pile(Class<?> kind, int count) { return (kind == Gold.class ? new Gold() : kind == EnergyCrystal.class ? new EnergyCrystal() : new LiquidMetal()).quantity(count); }

	/** What an enemy drops beside {@code drop}: more of the same, but other artifacts, since a second one of a kind is no use. */
	public static List<Item> beside(Item drop, int living) {
		List<Item> all = new ArrayList<>();
		int count = extra(drop.quantity(), living);
		if (count > 0 && piles(drop.getClass())) all.add(pile(drop.getClass(), count));
		else for (int i = 0; i < count; i++) all.add(another(drop instanceof Artifact ? Artifact.class : drop.getClass()));
		return all;
	}

	/**
	 * What there is to find on a floor, by kind. What a shop sells is not a find, and neither are the
	 * remains of an earlier hero. Of the crystal chests of a vault only one can be opened, so half of them count.
	 */
	public static Map<Class<?>, Integer> finds(Level level) {
		Map<Class<?>, Integer> all = new LinkedHashMap<>();
		int crystal = 0;
		for (Heap heap : level.heaps.valueList()) {
			if (heap.type == Heap.Type.FOR_SALE || heap.type == Heap.Type.REMAINS) continue;
			if (heap.type == Heap.Type.CRYSTAL_CHEST && crystal++ % 2 == 1) continue;
			for (Item i : heap.items) count(all, i);
		}
		for (Mob m : level.mobs) if (m instanceof Mimic mimic && !(m instanceof CrystalMimic) && !(m instanceof EbonyMimic) && mimic.items != null)
			for (Item i : mimic.items) count(all, i);
		return all;
	}

	private static void count(Map<Class<?>, Integer> all, Item i) { if (grows(i)) all.merge(kind(i), i.quantity(), Integer::sum); }

	/**
	 * Lays the party's share on a floor the game has just made. The floor itself stays exactly as
	 * solo play has it for this seed. Quest areas are left as they are, and boss floors have nothing to grow.
	 */
	static void stock(Level level, int living) {
		if (living <= 1 || Dungeon.branch != 0 || !(level instanceof RegularLevel)) return;
		Map<Class<?>, Integer> finds = finds(level);
		Random.pushGenerator(Dungeon.seedCurDepth() ^ SALT);
		try {
			finds.forEach((kind, usual) -> {
				int count = extra(usual, living);
				if (piles(kind)) {
					int piles = Math.min(count, living - 1);
					for (int i = 0; i < piles; i++) lay(level, pile(kind, count * (i + 1) / piles - count * i / piles));
				} else for (int i = 0; i < count; i++) lay(level, another(kind));
			});
		} finally {
			Random.popGenerator();
		}
	}

	private static void lay(Level level, Item item) {
		int cell = ((DropCellAccess) level).spdcoop$dropCell();
		if (cell < 0) return; // no room left
		// The game tramples the grass under what it lays down, so that it can be seen.
		if (level.map[cell] == Terrain.HIGH_GRASS || level.map[cell] == Terrain.FURROWED_GRASS) {
			level.map[cell] = Terrain.GRASS;
			level.losBlocking[cell] = false;
		}
		level.drop(item, cell);
	}
}
