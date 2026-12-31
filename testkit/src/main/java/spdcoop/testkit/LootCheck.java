package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.HighGrass;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import spdcoop.server.Room;
import spdcoop.server.Server;
import spdcoop.server.Stands;

/** A whole dungeon with two heroes: each finds loot of their own, as much as the other, and what they drop is there for both. */
final class LootCheck {
	private LootCheck() {}

	/** What lies there for one hero, by cell. */
	private static Map<Integer, List<Item>> lies(Room room, Hero h) {
		Map<Integer, List<Item>> all = new TreeMap<>();
		room.withHero(h, () -> { for (Heap heap : room.level().heaps.valueList()) all.put(heap.pos, new ArrayList<>(heap.items)); });
		return all;
	}

	private static Map<Integer, String> names(Room room, Hero h) {
		Map<Integer, String> all = new TreeMap<>();
		lies(room, h).forEach((cell, items) -> all.put(cell, items.stream().map(i -> i.getClass().getSimpleName() + i.quantity()).toList().toString()));
		return all;
	}

	private static Heap at(Room room, Hero h, int cell) {
		Heap[] heap = {null};
		room.withHero(h, () -> heap[0] = room.level().heaps.get(cell));
		return heap[0];
	}

	private static String kind(Item i) {
		if (i instanceof Bag) return "Bag";
		for (Generator.Category c : Generator.Category.values()) if (c != Generator.Category.WEAPON && c != Generator.Category.MISSILE) {
			for (int n = 0; n < c.classes.length; n++) if (c.classes[n] == i.getClass() && (c.defaultProbs == null || c.defaultProbs[n] > 0)) return c.name();
		}
		return i.getClass().getSimpleName();
	}

	static void run(NetCheck.Check check) {
		Server server = new Server();
		server.start(8181);
		List<String> wrong = new ArrayList<>();
		int things = 0, same = 0, alike = 0;
		Room mid = null;
		for (int depth = 1; depth <= 25; depth++) {
			Room room = server.open(depth, 0, HeroClass.WARRIOR, new Stands.Recording());
			if (depth == 7) mid = room;
			Hero a = room.hero(), b = room.addHero(HeroClass.MAGE);
			Map<Integer, List<Item>> la = lies(room, a), lb = lies(room, b);
			if (!la.keySet().equals(lb.keySet())) wrong.add(depth + ": cells " + la.keySet() + " and " + lb.keySet());
			for (int cell : la.keySet()) {
				List<Item> xs = la.get(cell), ys = lb.getOrDefault(cell, List.of());
				boolean own = at(room, a, cell) != at(room, b, cell);
				for (int i = 0; i < Math.min(xs.size(), ys.size()); i++) {
					Item x = xs.get(i), y = ys.get(i);
					things++;
					if (!own) {
						if (!(x instanceof Key) && !(x instanceof com.shatteredpixel.shatteredpixeldungeon.items.quest.CeremonialCandle)) wrong.add(depth + ": shared " + x);
						continue;
					}
					if (x == y) wrong.add(depth + ": the same " + x);
					if (x.getClass() == y.getClass()) same++;
					else alike++;
					if (x instanceof Key) wrong.add(depth + ": a key of their own " + x);
					boolean must = x instanceof PotionOfStrength || x instanceof ScrollOfUpgrade;
					if (must && x.getClass() != y.getClass()) wrong.add(depth + ": " + x + " and " + y);
					// Those whose artifacts have run out find a ring. Potions and scrolls can be of the exotic sort.
					if (!kind(x).equals(kind(y)) && !(x instanceof Artifact) && !y.getClass().getName().contains("exotic")) wrong.add(depth + ": " + x + " (" + kind(x) + ") and " + y);
					if (x.isUpgradable() && !(x instanceof Artifact) && x.trueLevel() != y.trueLevel()) wrong.add(depth + ": level " + x + " and " + y);
					if (x.quantity() != y.quantity()) wrong.add(depth + ": " + x.quantity() + " " + x + " and " + y.quantity());
				}
			}
			if (la.values().stream().mapToInt(List::size).sum() != lb.values().stream().mapToInt(List::size).sum()) wrong.add(depth + ": not as many");
		}
		check.check("each of two heroes finds as much as the other, in the same places, and as good", things > 200 && wrong.isEmpty(), things + " things, wrong " + wrong);
		check.check("but not the same", alike > 60, alike + " different, " + same + " of the same class");

		Room room = mid;
		Hero a = room.hero(), b = room.heroes().get(1);
		int cell = lies(room, a).keySet().stream().filter(c -> at(room, a, c).type == Heap.Type.HEAP && at(room, a, c) != at(room, b, c)).findFirst().orElseThrow();
		int left = lies(room, b).get(cell).size();
		room.withHero(a, () -> { while (room.level().heaps.get(cell) != null) room.level().heaps.get(cell).pickUp(); });
		boolean stays = at(room, a, cell) == null && at(room, b, cell) != null && at(room, b, cell).items.size() == left;
		check.check("what one takes is still there for the other", stays, "");
		Item gift = new WandOfFrost();
		List<Item> bobs = new ArrayList<>(at(room, b, cell).items);
		room.withHero(a, () -> room.level().drop(gift, cell));
		boolean both = at(room, a, cell) == at(room, b, cell) && at(room, b, cell).items.contains(gift);
		boolean moved = lies(room, b).entrySet().stream().anyMatch(e -> e.getKey() != cell && e.getValue().containsAll(bobs) && room.level().distance(e.getKey(), cell) <= 2);
		room.withHero(b, () -> room.level().heaps.get(cell).pickUp());
		check.check("what one drops is there for both, once, and nothing is lost under it", both && moved && at(room, a, cell) == null && at(room, b, cell) == null, both + " " + moved);

		// Onto what is still lying there for whoever drops it.
		int own = lies(room, a).keySet().stream().filter(c -> at(room, a, c).type == Heap.Type.HEAP && at(room, b, c) != at(room, a, c)).findFirst().orElseThrow();
		List<Item> under = new ArrayList<>(at(room, a, own).items);
		Item given = new WandOfFrost();
		room.withHero(a, () -> room.level().drop(given, own));
		boolean shared = at(room, b, own) != null && at(room, b, own).items.contains(given) && at(room, a, own) == at(room, b, own);
		boolean kept = lies(room, a).entrySet().stream().anyMatch(e -> e.getKey() != own && e.getValue().containsAll(under));
		room.withHero(b, () -> room.level().heaps.get(own).pickUp());
		check.check("what somebody drops onto their own things is there for both too", shared && kept, shared + " " + kept);

		// Into a chest that only the other one still sees.
		int chest = lies(room, a).keySet().stream().filter(c -> at(room, b, c) != null && at(room, b, c) != at(room, a, c)).findFirst().orElseThrow();
		at(room, b, chest).type = Heap.Type.LOCKED_CHEST;
		int full = at(room, b, chest).items.size();
		room.withHero(a, () -> { room.level().heaps.get(chest).destroy(); room.level().drop(gift, chest); });
		int[] lay = {-1};
		lies(room, b).forEach((c, items) -> { if (items.contains(gift)) lay[0] = c; });
		check.check("nothing falls into a chest that somebody else sees there", lay[0] >= 0 && lay[0] != chest && at(room, b, chest).items.size() == full && at(room, a, lay[0]) == at(room, b, lay[0]), "at " + lay[0] + " for " + chest);

		// One key for all, and everyone's own thing in the chest.
		int locked = chest;
		room.withHero(a, () -> spdcoop.server.Loot.give(a, new PotionOfStrength(), locked).type = Heap.Type.LOCKED_CHEST);
		int mine = at(room, a, locked) == null ? 0 : at(room, a, locked).items.size();
		room.withHero(a, () -> { Notes.add(new GoldenKey(7)); room.level().heaps.get(locked).open(a); });
		int[] keys = {0};
		room.withHero(b, () -> keys[0] = Notes.keyCount(new GoldenKey(7)));
		room.withHero(a, () -> Notes.remove(new GoldenKey(7)));
		check.check("a key is everybody's, and a chest it opens is open to all, with something in it for each", keys[0] == 1 && mine == 1 && at(room, a, locked).type == Heap.Type.HEAP
				&& at(room, b, locked).type == Heap.Type.CHEST && at(room, b, locked).items.size() == full, keys[0] + " key");

		// A thief gives back what they took, to all.
		Thief thief = new Thief();
		Item stolen = new WandOfFrost();
		room.withHero(a, () -> {
			thief.pos = cell;
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(thief);
			thief.item = stolen;
			thief.die(null);
		});
		check.check("what a thief took lies there for both", at(room, a, cell) != null && at(room, a, cell).items.contains(stolen) && at(room, b, cell).items.contains(stolen), "");

		// What a boss leaves, and what a mimic was.
		Class<?>[] kinds = {GooBlob.class, WornKey.class, KingsCrown.class};
		int[][] got = new int[2][3];
		int[] inside = {0, 0};
		int open = cell;
		room.withHero(a, () -> {
			for (Mob boss : List.of(new Goo(), new DwarfKing(), Mimic.spawnAt(open, new WandOfFrost()))) {
				boss.pos = open;
				com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(boss);
				if (boss instanceof Mimic m) m.stopHiding();
				boss.alignment = com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ENEMY;
				boss.die(null);
			}
		});
		for (int k = 0; k < 2; k++) for (List<Item> items : lies(room, k == 0 ? a : b).values()) for (Item i : items) {
			for (int n = 0; n < kinds.length; n++) if (kinds[n].isInstance(i)) got[k][n] += i.quantity();
			if (i instanceof Wand && i != stolen && i != gift) inside[k]++;
		}
		check.check("a boss leaves everyone as much as alone, and one key", got[0][0] >= 2 && got[0][0] <= 4 && got[1][0] == got[0][0] && got[0][1] == 1 && got[1][1] == 1 && got[0][2] == 1 && got[1][2] == 1,
				java.util.Arrays.deepToString(got));
		check.check("everyone finds a wand of their own in a mimic", inside[0] >= 1 && inside[1] >= 1, inside[0] + " and " + inside[1]);

		// Grass, a thousand times.
		int[] found = {0, 0};
		int[] grass = {-1};
		for (int c = 0; c < room.level().length() && grass[0] < 0; c++) if (room.level().map[c] == Terrain.EMPTY && at(room, a, c) == null && at(room, b, c) == null) grass[0] = c;
		for (int n = 0; n < 1000; n++) {
			room.withHero(a, () -> { room.level().map[grass[0]] = Terrain.HIGH_GRASS; HighGrass.trample(room.level(), grass[0]); });
			for (int k = 0; k < 2; k++) {
				Heap heap = at(room, k == 0 ? a : b, grass[0]);
				if (heap == null) continue;
				found[k]++;
				room.withHero(k == 0 ? a : b, heap::destroy);
			}
		}
		check.check("everyone finds as much in the grass", found[0] > 140 && found[0] < 260 && found[1] > 140 && found[1] < 260, found[0] + " and " + found[1]);

		// A save keeps them apart.
		try {
			Map<Integer, String> wasA = names(room, a), wasB = names(room, b);
			var save = Room.class.getDeclaredMethod("save");
			var restore = Room.class.getDeclaredMethod("restore", int.class, int.class, float.class, byte[].class, Stands.Sink.class);
			save.setAccessible(true);
			restore.setAccessible(true);
			Room again = (Room) restore.invoke(null, 7, 0, 0f, save.invoke(room), new Stands.Recording());
			check.check("a save knows whose is what", !wasA.equals(wasB) && names(again, a).equals(wasA) && names(again, b).equals(wasB), wasA + " and " + wasB + " then " + names(again, a) + " and " + names(again, b));
		} catch (ReflectiveOperationException e) {
			check.check("a save knows whose is what", false, e + " " + e.getCause());
		}

		// Fire burns both.
		int fire = grass[0];
		room.withHero(a, () -> spdcoop.server.Loot.give(a, new ScrollOfRage(), fire));
		room.withHero(b, () -> spdcoop.server.Loot.give(b, new ScrollOfRage(), fire));
		boolean there = at(room, a, fire) != null && at(room, b, fire) != null;
		room.withHero(a, () -> com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.burn(fire));
		check.check("fire burns everyone's scrolls", there && at(room, a, fire) == null && at(room, b, fire) == null, "");
	}
}
