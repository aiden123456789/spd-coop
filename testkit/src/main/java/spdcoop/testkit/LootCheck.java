package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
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

/** The same dungeon made for parties of different sizes: only its potions, scrolls and food grow in number. */
final class LootCheck {
	private LootCheck() {}

	/** What lies on one floor. */
	private static final class Floor {
		int depth, potions, scrolls, food, healing, special, onBadCell;
		/** Healing among the open potions, which grows by the rule for healing and not by theirs. */
		int openHealing;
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
			int all = 0, meals = 0, cures = 0;
			for (int i = 0; i < solo.size(); i++) {
				Floor one = solo.get(i), many = party.get(i);
				all += many.potions + many.scrolls;
				float need = 1.25f * (Math.min(5, living) - 1);
				meals += many.food;
				cures += many.healing;
				if (!grew(many.food - one.food, one.food * need)) wrong.add(one.depth + ": food " + one.food + " to " + many.food);
				if (many.healing - one.healing < (int) (one.healing * need)) wrong.add(one.depth + ": healing " + one.healing + " to " + many.healing);
				int plain = one.potions - one.openHealing;
				float least = (int) (plain * (times - 1)) + (int) (one.healing * need), most = (float) (Math.ceil(plain * (times - 1)) + Math.ceil(one.healing * need));
				if (many.potions - one.potions < least || many.potions - one.potions > most || !fits(one.scrolls, many.scrolls, times))
					wrong.add(one.depth + ": potions " + one.potions + " to " + many.potions + ", scrolls " + one.scrolls + " to " + many.scrolls);
				if (one.special != many.special) wrong.add(one.depth + ": strength and upgrades " + one.special + " to " + many.special);
				if (!one.rest.equals(many.rest)) wrong.add(one.depth + ": the rest " + one.rest + " to " + many.rest);
				if (many.onBadCell > 0) wrong.add(one.depth + ": " + many.onBadCell + " items out of reach");
			}
			int fed = solo.stream().mapToInt(f -> f.food).sum(), cured = solo.stream().mapToInt(f -> f.healing).sum();
			int counted = Math.min(5, living);
			check.check("each of " + counted + " heroes finds more food and healing than alone", fed > 0 && cured > 0 && meals > fed * counted && cures > cured * counted,
					"food " + fed + " to " + meals + ", healing " + cured + " to " + cures);
			check.check("floors for " + living + " heroes hold " + times + " times the potions and scrolls, more food and healing, and nothing else changes", wrong.isEmpty(),
					usual + " became " + all + (wrong.isEmpty() ? "" : ", " + wrong));
		}
	}

	/** A half is an even chance, so either neighbour is right. */
	private static boolean fits(int one, int many, float times) {
		return many == (int) Math.floor(one * times) || many == (int) Math.ceil(one * times);
	}

	private static boolean grew(int by, float wanted) { return by == (int) Math.floor(wanted) || by == (int) Math.ceil(wanted); }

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
					boolean found = h.type != Heap.Type.FOR_SALE;
					if (found && i instanceof PotionOfHealing) {
						f.healing += i.quantity();
						if (open) f.openHealing++;
					}
					if (found && i instanceof Food) f.food += i.quantity();
					else if (open && i instanceof Potion) f.potions++;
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
