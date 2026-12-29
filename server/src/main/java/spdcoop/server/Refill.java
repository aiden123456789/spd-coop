package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.CrystalKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import spdcoop.realtime.RealTime;

/**
 * What a floor of a public dungeon gets back, in the online version's numbers. Every five seconds a few new things
 * lie about, until there are as many as when the floor was made. Twenty seconds after somebody opens a chest there
 * is another, with its key if it needs one. As with everything in the dungeon, each hero gets back their own
 * ({@link Loot}), and only keys are for all. {@link GameServer} brings the bosses back.
 *
 * <p>Only while somebody is on the floor, only on ordinary floors, and only with {@link Rules#open}.
 */
final class Refill {
	private static final float WAVE = 5, CHEST = 20;
	/** New things in one wave, for each hero. */
	private static final int THINGS = 3;
	private static final int MOST_IN_CHEST = 3;
	private static final String STOCK = "stock", CHESTS = "looted", WHOSE = "looters";

	private static final class Looted {
		final int hero;
		final Heap.Type type;
		float left = CHEST;

		Looted(int hero, Heap.Type type) {
			this.hero = hero;
			this.type = type;
		}
	}

	private final Loot loot;
	/** How many things lay here for a hero when the floor was made. */
	private int stock;
	private float next = WAVE;
	private final List<Looted> looted = new ArrayList<>();

	Refill(Loot loot) {
		this.loot = loot;
		stock = loot.lying();
	}

	void store(Bundle b) {
		b.put(STOCK, stock);
		String[] types = new String[looted.size()];
		for (int i = 0; i < types.length; i++) types[i] = looted.get(i).type.name();
		b.put(CHESTS, types);
		b.put(WHOSE, looted.stream().mapToInt(l -> l.hero).toArray());
	}

	void restore(Bundle b) {
		if (!b.contains(STOCK)) return; // saved before there were public dungeons: as many as lie there now
		stock = b.getInt(STOCK);
		if (!b.contains(WHOSE)) return; // from when a chest was everybody's
		String[] types = b.getStringArray(CHESTS);
		int[] whose = b.getIntArray(WHOSE);
		for (int i = 0; i < types.length; i++) looted.add(new Looted(whose[i], Heap.Type.valueOf(types[i])));
	}

	/** This hero is lost for good. */
	void forget(Hero h) { looted.removeIf(l -> l.hero == h.id()); }

	/** Somebody has opened this kind of heap here. */
	void looted(Hero h, Heap.Type type) {
		if (type == Heap.Type.CHEST || type == Heap.Type.LOCKED_CHEST || type == Heap.Type.CRYSTAL_CHEST) looted.add(new Looted(h.id(), type));
	}

	/** One step of the floor, which is current. */
	void step(Level level, List<Hero> heroes) {
		if (Dungeon.branch != 0 || Dungeon.bossLevel() || !(level instanceof RegularLevel)) return;
		next -= RealTime.DT;
		if (next <= 0) {
			next = WAVE;
			for (Hero h : heroes) for (int n = Math.min(stock - loot.lying(h), THINGS); n > 0; n--) loot.add(h, Heap.Type.HEAP, List.of(thing()));
		}
		for (Iterator<Looted> all = looted.iterator(); all.hasNext(); ) {
			Looted l = all.next();
			l.left -= RealTime.DT;
			if (l.left > 0) continue;
			for (Hero h : heroes) { // and when they are elsewhere, once they are back
				if (h.id() != l.hero) continue;
				all.remove();
				chest(h, l.type);
				break;
			}
		}
	}

	private void chest(Hero h, Heap.Type type) {
		List<Item> inside = new ArrayList<>();
		for (int n = Random.IntRange(1, MOST_IN_CHEST); n > 0; n--) inside.add(thing());
		if (!loot.add(h, type, inside)) return;
		if (type == Heap.Type.LOCKED_CHEST) loot.add(h, new GoldenKey(Dungeon.depth));
		else if (type == Heap.Type.CRYSTAL_CHEST) loot.add(h, new CrystalKey(Dungeon.depth));
	}

	/** Any common thing. Strength and upgrades never come back, and the game's own supply of kinds is left alone. */
	private static Item thing() {
		float roll = Random.Float();
		if (roll < 0.15f) return Generator.randomArmor(Dungeon.depth / 5);
		if (roll < 0.22f) return Generator.randomMissile(Dungeon.depth / 5, true);
		return Generator.randomUsingDefaults(roll < 0.50f ? Generator.Category.POTION : roll < 0.78f ? Generator.Category.SCROLL
				: roll < 0.92f ? Generator.Category.STONE : Generator.Category.FOOD);
	}
}
