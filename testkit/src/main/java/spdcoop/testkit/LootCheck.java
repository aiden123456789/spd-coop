package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import spdcoop.server.PartyLoot;
import spdcoop.server.Room;
import spdcoop.server.Server;
import spdcoop.server.Stands;

/** The same dungeon made for parties of different sizes: everything there is to find grows in number, but for weapons, armor and the like. */
final class LootCheck {
	private LootCheck() {}

	/** What lies on one floor. */
	private static final class Floor {
		int depth, onBadCell;
		/** What counts as a find, by kind, and all there is of each kind that grows, wherever it lies. */
		Map<Class<?>, Integer> finds;
		final Map<Class<?>, Integer> grown = new java.util.HashMap<>();
		/** Everything the party's size must not change. */
		final Map<String, Integer> rest = new TreeMap<>();
	}

	static void run(NetCheck.Check check) {
		List<Floor> solo = dungeon(1), again = dungeon(1);
		boolean same = true;
		int usual = 0;
		Map<String, Integer> kinds = new TreeMap<>();
		for (int i = 0; i < solo.size(); i++) {
			same &= solo.get(i).rest.equals(again.get(i).rest) && solo.get(i).grown.equals(again.get(i).grown);
			solo.get(i).finds.forEach((k, n) -> kinds.merge(k.getSimpleName(), n, Integer::sum));
		}
		for (int n : kinds.values()) usual += n;
		check.check("a floor for one hero is the same every time", same && usual > 0, "to find on " + solo.size() + " floors: " + kinds);
		for (int living : new int[] {2, 3, 5, 7}) {
			List<Floor> party = dungeon(living);
			int counted = Math.min(5, living);
			float more = 1.25f * (counted - 1);
			List<String> wrong = new ArrayList<>();
			Map<String, Integer> all = new TreeMap<>();
			for (int i = 0; i < solo.size(); i++) {
				Floor one = solo.get(i), many = party.get(i);
				one.finds.forEach((k, n) -> {
					int by = many.grown.getOrDefault(k, 0) - one.grown.getOrDefault(k, 0);
					all.merge(k.getSimpleName(), by, Integer::sum);
					// Any potion may turn out to be a healing one.
					if (k == PotionOfHealing.class) {
						if (by < (int) (n * more)) wrong.add(one.depth + ": healing " + n + " and " + by);
					} else if (k == Potion.class) {
						int cures = one.finds.getOrDefault(PotionOfHealing.class, 0), both = by + many.grown.getOrDefault(PotionOfHealing.class, 0) - one.grown.getOrDefault(PotionOfHealing.class, 0);
						if (both < (int) (n * more) + (int) (cures * more) || both > Math.ceil(n * more) + Math.ceil(cures * more)) wrong.add(one.depth + ": potions " + n + " and " + both);
					} else if (by != (int) Math.floor(n * more) && by != (int) Math.ceil(n * more)) wrong.add(one.depth + ": " + k.getSimpleName() + " " + n + " and " + by);
				});
				if (!one.rest.equals(many.rest)) wrong.add(one.depth + ": the rest " + one.rest + " to " + many.rest);
				if (many.onBadCell > 0) wrong.add(one.depth + ": " + many.onBadCell + " items out of reach");
			}
			check.check("each of " + counted + " heroes finds more of everything than alone, and weapons, armor and keys stay as many", wrong.isEmpty() && all.get("Food") > 0,
					"more: " + all + (wrong.isEmpty() ? "" : ", wrong: " + wrong));
		}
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
			f.finds = PartyLoot.finds(room.level());
			for (Heap h : room.level().heaps.valueList()) {
				if (room.level().solid[h.pos]) f.onBadCell++;
				for (Item i : h.items) {
					if (h.type != Heap.Type.FOR_SALE && PartyLoot.grows(i)) f.grown.merge(PartyLoot.kind(i), i.quantity(), Integer::sum);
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
