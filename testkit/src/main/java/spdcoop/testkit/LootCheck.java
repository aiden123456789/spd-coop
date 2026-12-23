package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import spdcoop.server.Room;
import spdcoop.server.Server;
import spdcoop.server.Stands;

/** The same dungeon made for parties of different sizes: only its potions and scrolls grow in number. */
final class LootCheck {
	private LootCheck() {}

	/** What lies on one floor. */
	private static final class Floor {
		int depth, potions, scrolls, special, onBadCell;
		/** Everything the party's size must not change. */
		final Map<String, Integer> rest = new TreeMap<>();
	}

	static void run(NetCheck.Check check) {
		List<Floor> solo = dungeon(1), again = dungeon(1);
		boolean same = true;
		for (int i = 0; i < solo.size(); i++) same &= solo.get(i).rest.equals(again.get(i).rest) && solo.get(i).potions == again.get(i).potions && solo.get(i).scrolls == again.get(i).scrolls;
		int usual = solo.stream().mapToInt(f -> f.potions + f.scrolls).sum();
		check.check("a floor for one hero is the same every time", same && usual > 0, usual + " potions and scrolls on " + solo.size() + " floors");
		for (int living : new int[] {2, 3, 5, 7}) {
			List<Floor> party = dungeon(living);
			float times = 1 + 0.5f * (Math.min(5, living) - 1);
			List<String> wrong = new ArrayList<>();
			int all = 0;
			for (int i = 0; i < solo.size(); i++) {
				Floor one = solo.get(i), many = party.get(i);
				all += many.potions + many.scrolls;
				if (!fits(one.potions, many.potions, times) || !fits(one.scrolls, many.scrolls, times))
					wrong.add(one.depth + ": potions " + one.potions + " to " + many.potions + ", scrolls " + one.scrolls + " to " + many.scrolls);
				if (one.special != many.special) wrong.add(one.depth + ": strength and upgrades " + one.special + " to " + many.special);
				if (!one.rest.equals(many.rest)) wrong.add(one.depth + ": the rest " + one.rest + " to " + many.rest);
				if (many.onBadCell > 0) wrong.add(one.depth + ": " + many.onBadCell + " items out of reach");
			}
			check.check("floors for " + living + " heroes hold " + times + " times the potions and scrolls, and nothing else changes", wrong.isEmpty(),
					usual + " became " + all + (wrong.isEmpty() ? "" : ", " + wrong));
		}
	}

	/** A half is an even chance, so either neighbour is right. */
	private static boolean fits(int one, int many, float times) {
		return many == (int) Math.floor(one * times) || many == (int) Math.ceil(one * times);
	}

	/** Every main floor in turn, as a run would open them. */
	private static List<Floor> dungeon(int living) {
		Server server = new Server();
		server.start(8181);
		List<Floor> all = new ArrayList<>();
		for (int depth = 1; depth <= 25; depth++) {
			Room room = server.open(depth, 0, Room.hero(HeroClass.WARRIOR), living, new Stands.Recording());
			Floor f = new Floor();
			f.depth = depth;
			for (Heap h : room.level().heaps.valueList()) {
				boolean open = h.type == Heap.Type.HEAP || h.type == Heap.Type.FOR_SALE;
				if (room.level().solid[h.pos]) f.onBadCell++;
				for (Item i : h.items) {
					if (i instanceof PotionOfStrength || i instanceof ScrollOfUpgrade) f.special++;
					if (open && i instanceof Potion) f.potions++;
					else if (open && i instanceof Scroll) f.scrolls++;
					// Which bag a shop sells is a toss-up in the game itself, whatever the seed.
					else f.rest.merge(h.type + " " + (i instanceof Bag ? "Bag" : i.getClass().getSimpleName()), i.quantity(), Integer::sum);
				}
			}
			f.rest.put("mobs", room.level().mobs.size());
			all.add(f);
		}
		return all;
	}
}
