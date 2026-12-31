package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.ScrollHolder;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SupplyRation;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CeremonialCandle;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.ImpStatue;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.VaultBeacon;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.PetrifiedSeed;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lucky;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;
import com.watabou.utils.SparseArray;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import spdcoop.api.Goods;
import spdcoop.server.headless.Stage;
import spdcoop.server.headless.mixin.DropCellAccess;

/**
 * Whose things lie on a floor. Every hero finds loot of their own, as much as when playing alone, and sees nobody
 * else's. What a player drops is there for everyone. {@code docs/01-gameplay.md} has the rules.
 *
 * <p>The game keeps one map of what lies where. Here every hero has a map, and {@link Room} puts the right one into
 * {@code level.heaps} whenever the rules turn to another hero. A shared heap is the same object in all of them.
 * Whatever the game itself lays down with {@code Level.drop} is shared, unless it says here whose it is.
 */
public final class Loot {
	/** What lies there for one hero. */
	private final class View extends SparseArray<Heap> {
		/** Which artifacts this hero can still find; null until they are here. */
		float[] artifacts;

		Loot loot() { return Loot.this; }

		private void own(int cell, Heap heap) {
			Stage.add(heap);
			super.put(cell, heap);
		}

		private void lift(int cell) { super.remove(cell); }

		/** Anything the game lays down by itself is there for all. */
		@Override public Heap put(int cell, Heap heap) {
			Heap was = get(cell);
			makeRoom(cell);
			shared.add(heap);
			nobody.own(cell, heap);
			for (View v : views.values()) v.own(cell, heap);
			return was;
		}

		@Override public Heap remove(int cell) {
			Heap heap = super.remove(cell);
			if (heap != null && shared.remove(heap)) {
				if (nobody.get(cell) == heap) nobody.lift(cell);
				for (View v : views.values()) if (v.get(cell) == heap) v.lift(cell);
			}
			return heap;
		}
	}

	/** Something every hero finds here, in a version of their own. {@code needed} is what the floor cannot do without. */
	private record Find(Heap heap, boolean needed) {}

	private final Level level;
	private final Set<Heap> shared = Collections.newSetFromMap(new IdentityHashMap<>());
	private final Map<Integer, View> views = new LinkedHashMap<>();
	/** Only what is shared, for when the floor is empty. */
	private final View nobody = new View();
	private final List<Find> finds = new ArrayList<>();
	/** Whether somebody has been here. The first hero finds what the floor was made with, and others something like it. */
	private boolean opened;
	/** Whether what lies here was laid out for each hero, which older saves have not done. */
	private final boolean laid;

	/** The hero whose own drops are being laid down right now, or null. */
	private static Hero only;

	// ---- making a floor

	/** What the floor being made has to have: the potion that opens a room, strength. */
	private static final Set<Item> NEEDED = Collections.newSetFromMap(new IdentityHashMap<>());

	static {
		Goods.everywhere = Loot::everything;
	}

	static void making() { NEEDED.clear(); }

	public static void needed(Item item) { if (item != null) NEEDED.add(item); }

	/** Takes over a floor the game has just made. */
	Loot(Level level) {
		this.level = level;
		laid = true;
		for (Heap heap : level.heaps.valueList()) {
			if (heap.items.stream().noneMatch(Loot::common)) {
				finds.add(new Find(heap, heap.items.stream().anyMatch(NEEDED::contains)));
				continue;
			}
			if (heap.items.stream().allMatch(Loot::common)) {
				nobody.put(heap.pos, heap);
				continue;
			}
			// A key among other things, which are everyone's own. It lies beside them.
			Heap keys = new Heap();
			keys.pos = near(heap.pos, c -> !level.pit[c] && level.heaps.get(c) == null && nobody.get(c) == null);
			for (Item i : heap.items) if (common(i)) keys.items.add(i);
			heap.items.removeAll(keys.items);
			nobody.put(keys.pos, keys);
			finds.add(new Find(heap, heap.items.stream().anyMatch(NEEDED::contains)));
		}
		NEEDED.clear();
		level.heaps = nobody;
	}

	/** What there is one of for the whole party, whoever comes by it: keys, since a door is the same for everyone, the Amulet, what the vault is about, and what is good for the Wandmaker's quest only. */
	private static boolean common(Item i) {
		return i instanceof Key || i instanceof Amulet || i instanceof ImpStatue || i instanceof EscapeCrystal || i instanceof VaultBeacon
				|| i instanceof CorpseDust || i instanceof CeremonialCandle;
	}

	/** Somebody has unlocked a chest. It is not locked any more for anybody, and everyone finds something of their own in it. */
	public static void unlocked(Heap chest) {
		Loot l = here();
		if (l == null || chest.type != Heap.Type.LOCKED_CHEST && chest.type != Heap.Type.CRYSTAL_CHEST) return;
		List<Heap> all = new ArrayList<>();
		for (View v : l.views.values()) all.add(v.get(chest.pos));
		for (Find f : l.finds) if (f.heap.pos == chest.pos) all.add(f.heap);
		for (Heap other : all) if (other != null && other != chest && other.type == chest.type) other.type = Heap.Type.CHEST;
	}

	// ---- whose map it is

	private static Loot here() { return Dungeon.level != null && Dungeon.level.heaps instanceof View v ? v.loot() : null; }

	/** Shows the rules what lies here for this hero. */
	void show(Hero h) { level.heaps = view(h); }

	/** Shows them only what is shared. */
	void showShared() { level.heaps = nobody; }

	private View view(Hero h) {
		View v = views.get(h.id());
		if (v != null) {
			v.artifacts = Room.purse(h).artifacts;
			return v;
		}
		v = new View();
		v.artifacts = Room.purse(h).artifacts;
		for (Heap heap : shared) v.own(heap.pos, heap);
		views.put(h.id(), v);
		boolean first = !opened;
		opened = true;
		for (Find f : finds) deliver(v, h, f, first);
		if (!first && laid) personal(v, h);
		return v;
	}

	/** Everything that lies here for anybody, and what is kept for those who have not been here. */
	private static List<Heap> everything() {
		Loot l = here();
		if (l == null) return Dungeon.level.heaps.valueList();
		Set<Heap> all = Collections.newSetFromMap(new IdentityHashMap<>());
		for (View v : l.views.values()) all.addAll(v.valueList());
		all.addAll(l.shared);
		for (Find f : l.finds) all.add(f.heap);
		return new ArrayList<>(all);
	}

	private void deliver(View v, Hero h, Find f, boolean first) {
		Heap heap = (Heap) copy(f.heap);
		boolean goods = heap.type == Heap.Type.FOR_SALE;
		if (!first) {
			heap.items.removeIf(i -> i instanceof DriedRose.Petal || i instanceof SupplyRation
					|| i instanceof TimekeepersHourglass.sandBag && h.belongings.getItem(TimekeepersHourglass.class) == null);
		}
		List<Item> items = new ArrayList<>();
		for (Item i : heap.items) items.add(first || f.needed ? taken(v, i) : like(v, h, i, goods));
		items.removeIf(Objects::isNull);
		if (items.isEmpty()) return;
		heap.items.clear();
		heap.items.addAll(items);
		if (heap.haunted) {
			heap.haunted = false;
			heap.setHauntedIfCursed();
		}
		if (v.get(heap.pos) != null) heap.pos = near(heap.pos, c -> v.get(c) == null);
		v.own(heap.pos, heap);
	}

	/** What the game lays out for the very hero who comes: petals for their rose, and rations for their talent. */
	private void personal(View v, Hero h) {
		if (Dungeon.branch != 0 || !(level instanceof RegularLevel)) return;
		DriedRose rose = h.belongings.getItem(DriedRose.class);
		if (rose != null && rose.isIdentified() && !rose.cursed && Ghost.Quest.completed()) {
			int petals = (int) Math.ceil((float) (Dungeon.depth / 2 - rose.droppedPetals) / 3);
			for (int i = 0; i < petals && rose.droppedPetals < 11; i++, rose.droppedPetals++) lay(v, new DriedRose.Petal());
		}
		if (h.hasTalent(Talent.CACHED_RATIONS)) {
			Talent.CachedRationsDropped had = Buff.affect(h, Talent.CachedRationsDropped.class);
			int floor = (int) (2 + had.count()) + (had.count() > 4 ? 1 : 0);
			if (Dungeon.depth >= floor && had.count() < 2 + 2 * h.pointsInTalent(Talent.CACHED_RATIONS)) {
				lay(v, new SupplyRation());
				had.countUp(2);
			}
		}
	}

	private void lay(View v, Item item) {
		int cell = ((DropCellAccess) level).spdcoop$dropCell();
		if (cell >= 0) place(v, item, cell);
	}

	// ---- something like it

	private static Bundlable copy(Bundlable what) {
		Bundle b = new Bundle();
		b.put("it", what);
		return b.get("it");
	}

	/** The categories whose things are as good as each other. */
	private static final Generator.Category[] ALIKE = {Generator.Category.POTION, Generator.Category.SCROLL, Generator.Category.SEED,
			Generator.Category.STONE, Generator.Category.WAND, Generator.Category.RING,
			Generator.Category.WEP_T1, Generator.Category.WEP_T2, Generator.Category.WEP_T3, Generator.Category.WEP_T4, Generator.Category.WEP_T5,
			Generator.Category.MIS_T1, Generator.Category.MIS_T2, Generator.Category.MIS_T3, Generator.Category.MIS_T4, Generator.Category.MIS_T5};

	/** Another hero's version of an item: any of its kind, and gear as good as the original. What has no kind is the same for all. */
	private static Item like(View v, Hero h, Item i, boolean goods) {
		if (i instanceof Artifact) return artifact(v);
		if (goods && i instanceof Bag) return bag(h, i);
		boolean gear = i instanceof Weapon || i instanceof Armor || i instanceof Wand || i instanceof Ring;
		if (goods && !gear) return (Item) copy(i); // a shop always has some things
		if (i instanceof Armor) return asGood(i, Generator.random(i.getClass()));
		for (Generator.Category c : ALIKE) {
			float[] odds = c.defaultProbsTotal != null ? c.defaultProbsTotal : c.defaultProbs;
			for (int n = 0; n < c.classes.length; n++) {
				if (c.classes[n] != i.getClass() || odds[n] <= 0) continue;
				Item other = Generator.randomUsingDefaults(c);
				return gear ? asGood(i, other) : other.quantity(i.quantity());
			}
		}
		return (Item) copy(i);
	}

	private static Item asGood(Item i, Item other) {
		other.level(i.trueLevel());
		other.quantity(i.quantity());
		other.cursed = i.cursed;
		other.cursedKnown = i.cursedKnown;
		if (i instanceof Weapon a && other instanceof Weapon b) {
			if (a.hasGoodEnchant() && !b.hasGoodEnchant()) b.enchant();
			else if (!a.hasGoodEnchant() && b.hasGoodEnchant() || !a.hasCurseEnchant() && b.hasCurseEnchant()) b.enchant(null);
		} else if (i instanceof Armor a && other instanceof Armor b) {
			if (a.hasGoodGlyph() && !b.hasGoodGlyph()) b.inscribe();
			else if (!a.hasGoodGlyph() && b.hasGoodGlyph() || !a.hasCurseGlyph() && b.hasCurseGlyph()) b.inscribe(null);
		}
		if (i.isIdentified()) other.identify(false);
		return other;
	}

	/** Nobody finds the same artifact twice, as in the game. With none left it is a ring. */
	private static Item artifact(View v) {
		int n = Random.chances(v.artifacts);
		if (n < 0) return Generator.randomUsingDefaults(Generator.Category.RING);
		v.artifacts[n] = 0;
		return ((Item) Reflection.newInstance(Generator.Category.ARTIFACT.classes[n])).random();
	}

	/** The item itself, unless it is an artifact this hero has had already. */
	private static Item taken(View v, Item i) {
		if (!(i instanceof Artifact)) return i;
		Class<?>[] all = Generator.Category.ARTIFACT.classes;
		for (int n = 0; n < all.length; n++) {
			if (all[n] != i.getClass()) continue;
			if (v.artifacts[n] <= 0) return artifact(v);
			v.artifacts[n] = 0;
		}
		return i;
	}

	/** The bag on sale, or another if this hero has it. */
	private static Item bag(Hero h, Item i) {
		for (Bag b : List.of((Bag) copy(i), new VelvetPouch(), new ScrollHolder(), new PotionBandolier(), new MagicalHolster())) {
			if (h.belongings.getItem(b.getClass()) == null) return b;
		}
		return null;
	}

	// ---- laying things down

	/**
	 * Something that was in the dungeon for whoever earns it, such as what a boss leaves: every hero of the run gets theirs,
	 * wherever they are. {@code item} itself goes to the current hero.
	 */
	public static Heap give(Level level, Item item, int cell) {
		Loot l = here();
		if (l == null || only != null || item == null || common(item) || Challenges.isItemBlocked(item)) return level.drop(item, cell);
		Hero hero = Dungeon.hero;
		QuestRewards.handed(item, party());
		for (Hero h : party()) {
			if (h == hero) continue;
			View v = l.view(h);
			l.place(v, like(v, h, item, false), cell);
		}
		return l.place(l.view(hero), item, cell);
	}

	/** The same for one hero. */
	public static Heap give(Hero h, Item item, int cell) {
		Loot l = here();
		return l == null ? Dungeon.level.drop(item, cell) : l.place(l.view(h), item, cell);
	}

	private static List<Hero> party() { return Stage.rewards != null ? Stage.rewards.heroes() : Stage.party != null ? Stage.party.get() : List.of(); }

	/** The game lays something down. While an enemy or the grass is searched for one hero, what comes of it is theirs, and this says where. Null if it goes the usual way. */
	public static Heap dropped(Level level, Item item, int cell) {
		Loot l = here();
		if (l == null || level != l.level || only == null || item == null || common(item) || Challenges.isItemBlocked(item)) return null;
		return l.place(l.view(only), item, cell);
	}

	/** Something more to find lies here for this hero alone, somewhere in an ordinary room: loose, or several things in a chest. */
	boolean add(Hero h, Heap.Type type, List<Item> items) {
		View v = view(h);
		int cell = cell(v);
		if (cell < 0) return false;
		Heap heap = null;
		for (Item i : items) heap = place(v, i, cell);
		if (heap != null) heap.type = type;
		return true;
	}

	/** Somewhere in an ordinary room lies a key, for whoever finds it. */
	void add(Hero h, Key key) {
		int cell = cell(view(h));
		if (cell >= 0) level.drop(key, cell);
	}

	/** Where the game would lay something for this hero. It tramples the grass there, so that it can be seen. -1 if there is no room. */
	private int cell(View v) {
		SparseArray<Heap> was = level.heaps;
		level.heaps = v;
		try {
			int cell = ((DropCellAccess) level).spdcoop$dropCell();
			if (cell >= 0 && (level.map[cell] == Terrain.HIGH_GRASS || level.map[cell] == Terrain.FURROWED_GRASS)) {
				level.map[cell] = Terrain.GRASS;
				level.losBlocking[cell] = false;
			}
			return cell;
		} finally {
			level.heaps = was;
		}
	}

	/** How many things there are to find for this hero. A shop's goods are not for finding, and a chest is one, whatever is in it. */
	int lying(Hero h) { return lying(view(h)); }

	private static int lying(SparseArray<Heap> heaps) {
		int n = 0;
		for (Heap heap : heaps.valueList()) if (heap.type != Heap.Type.FOR_SALE) n++;
		return n;
	}

	/** The same for the hero with the most, or for the first to come if nobody has been here. */
	int lying() {
		int most = 0;
		for (View v : views.values()) most = Math.max(most, lying(v));
		if (!views.isEmpty()) return most;
		return lying(nobody) + (int) finds.stream().filter(f -> f.heap.type != Heap.Type.FOR_SALE).count();
	}

	/** This hero is lost for good, and so is what only they could find. */
	void forget(Hero h) { views.remove(h.id()); }

	/** What lies here goes to the same places of another floor, which is the current one, and stays whose it was. */
	void moveTo(Loot there, List<Hero> heroes) {
		for (Heap heap : List.copyOf(shared)) for (Item i : List.copyOf(heap.items)) there.level.drop(i, heap.pos);
		for (Hero h : heroes) {
			View mine = views.get(h.id());
			if (mine == null) continue;
			for (Heap heap : mine.valueList()) if (!shared.contains(heap)) for (Item i : List.copyOf(heap.items)) there.place(there.view(h), i, heap.pos);
		}
	}

	private Heap place(View v, Item item, int cell) {
		IntPredicate fits = c -> !level.pit[c] && (v.get(c) == null || !shared.contains(v.get(c)) && v.get(c).type == Heap.Type.HEAP);
		if (!fits.test(cell)) cell = near(cell, fits);
		Heap heap = v.get(cell);
		if (heap == null) {
			heap = new Heap();
			heap.pos = cell;
			heap.drop(item);
			v.own(cell, heap);
		} else heap.drop(item);
		return heap;
	}

	/**
	 * Where something shared lands. It never goes into a chest or among the goods that somebody else sees there, and loose
	 * things that are somebody's own move aside: added to them it would be theirs, and hidden from everyone else.
	 */
	public static int landing(Level level, int cell) {
		Loot l = here();
		if (l == null || level != l.level || level.pit[cell] || level.map[cell] == Terrain.CHASM) return cell;
		int at = l.closed(cell) ? l.near(cell, c -> !level.pit[c] && !l.closed(c)) : cell;
		l.makeRoom(at);
		return at;
	}

	private boolean closed(int cell) {
		for (View v : views.values()) {
			Heap heap = v.get(cell);
			if (heap != null && !shared.contains(heap) && heap.type != Heap.Type.HEAP) return true;
		}
		return false;
	}

	/** Loose things that are somebody's own make room for something shared. */
	private void makeRoom(int cell) {
		for (View v : views.values()) {
			Heap heap = v.get(cell);
			if (heap == null || shared.contains(heap)) continue;
			move(v, heap, near(cell, c -> c != cell && !level.pit[c] && v.get(c) == null));
		}
	}

	private void move(View v, Heap heap, int to) {
		v.lift(heap.pos);
		heap.pos = to;
		v.own(to, heap);
	}

	/** The nearest cell on foot that will do, or this one. The game may be in the middle of using its own path finder. */
	private int near(int from, IntPredicate good) {
		boolean[] seen = new boolean[level.length()];
		int[] queue = new int[level.length()];
		int head = 0, tail = 0;
		queue[tail++] = from;
		seen[from] = true;
		while (head < tail) {
			int at = queue[head++];
			if (level.passable[at] && good.test(at)) return at;
			for (int o : PathFinder.NEIGHBOURS8) {
				int c = at + o;
				if (c < 0 || c >= seen.length || seen[c] || !level.passable[c] || !level.adjacent(at, c)) continue;
				seen[c] = true;
				queue[tail++] = c;
			}
		}
		return from;
	}

	/** A boss has rebuilt the floor. What cannot be reached any more from this cell now lies near it. */
	void gather(int at) {
		PathFinder.buildDistanceMap(at, level.passable);
		boolean[] reached = new boolean[level.length()];
		for (int c = 0; c < reached.length; c++) reached[c] = PathFinder.distance[c] != Integer.MAX_VALUE;
		for (View v : views.values()) for (Heap heap : v.valueList()) {
			if (!shared.contains(heap) && !reached[heap.pos]) move(v, heap, near(at, c -> !level.pit[c] && v.get(c) == null));
		}
	}

	/** While this is on, the rules see only what is shared: a boss's floor is put away and brought back without anybody's own things. */
	public static void sharedOnly(boolean on) {
		Loot l = here();
		if (l == null) return;
		if (on) l.showShared();
		else l.show(Dungeon.hero);
	}

	// ---- enemies and grass

	/** What enemies drop less and less of. Every hero has a count of their own. */
	private static final Dungeon.LimitedDrops[] RARE = {Dungeon.LimitedDrops.SWARM_HP, Dungeon.LimitedDrops.NECRO_HP, Dungeon.LimitedDrops.BAT_HP,
			Dungeon.LimitedDrops.WARLOCK_HP, Dungeon.LimitedDrops.SLIME_WEP, Dungeon.LimitedDrops.SKELE_WEP, Dungeon.LimitedDrops.THEIF_MISC,
			Dungeon.LimitedDrops.GUARD_ARM, Dungeon.LimitedDrops.SHAMAN_WAND, Dungeon.LimitedDrops.DM200_EQUIP, Dungeon.LimitedDrops.GOLEM_EQUIP};

	static int[] counts() { return Arrays.stream(RARE).mapToInt(d -> d.count).toArray(); }

	private static void counts(int[] to) { for (int i = 0; i < RARE.length; i++) RARE[i].count = to[i]; }

	/** An enemy has been slain. It is searched once for every hero on the floor, by the game's own rules. */
	public static void search(Mob mob) {
		if (here() == null || only != null || Stage.party == null) {
			mob.rollToDropLoot();
			return;
		}
		if (mob instanceof Thief t && t.item != null) { // it was a player's
			Item back = t.item;
			t.item = null;
			Dungeon.level.drop(back, mob.pos).sprite.drop();
			if (back instanceof Honeypot.ShatteredPot pot) pot.dropPot(mob, mob.pos);
		}
		if (mob instanceof Mimic m && m.items != null) {
			List<Item> inside = m.items;
			m.items = null;
			for (Item i : inside) give(Dungeon.level, i, mob.pos).sprite.drop();
		}
		Hero slayer = Dungeon.hero;
		about(slayer, mob::rollToDropLoot);
		// The luck was in the slayer's weapon.
		Buff luck = mob.buff(Lucky.LuckProc.class);
		if (luck != null) luck.detach();
		for (Hero h : Stage.sharers.get()) if (h != slayer) about(h, mob::rollToDropLoot);
	}

	private static void about(Hero h, Runnable what) {
		Stage.turn.accept(h, () -> {
			Room.Purse purse = Room.purse(h);
			int[] counts = counts();
			float[] artifacts = Generator.Category.ARTIFACT.probs;
			counts(purse.rare);
			Generator.Category.ARTIFACT.probs = purse.artifacts;
			only = h;
			try {
				what.run();
			} finally {
				only = null;
				purse.rare = counts();
				counts(counts);
				Generator.Category.ARTIFACT.probs = artifacts;
			}
		});
	}

	/** Somebody walks through high grass, and every hero on the floor may find something there. */
	public static void grass(Level level, int cell, Runnable trample) {
		if (here() == null || only != null || Stage.party == null || Dungeon.hero == null || level.map[cell] != Terrain.HIGH_GRASS) {
			trample.run();
			return;
		}
		about(Dungeon.hero, trample);
		if (level.map[cell] == Terrain.HIGH_GRASS) return;
		Hero walker = Dungeon.hero;
		for (Hero h : Stage.party.get()) if (h != walker && h.isAlive()) about(h, () -> {
			// The odds of the game, for somebody without the sandals of nature.
			float seed = 1 / 25f * PetrifiedSeed.grassLootMultiplier() / (level instanceof VaultLevel ? 3 : 1);
			if (Random.Float() < seed) {
				boolean stone = Random.Float() < PetrifiedSeed.stoneInsteadOfSeedChance();
				level.drop(Generator.randomUsingDefaults(stone ? Generator.Category.STONE : Generator.Category.SEED), cell).sprite.drop();
			}
			if (Random.Float() < 1 / (level.feeling == Level.Feeling.GRASS ? 12f : 6f)) level.drop(new Dewdrop(), cell).sprite.drop();
		});
	}

	/** Fire, frost and blasts have just done this to what the current hero sees here, or are about to. It happens to the others' things too. */
	public static void others(int cell, Consumer<Heap> what) {
		Loot l = here();
		if (l == null || Stage.party == null || Stage.turn == null) return;
		Hero hero = Dungeon.hero;
		for (Hero h : Stage.party.get()) {
			if (h == hero) continue;
			Heap heap = l.view(h).get(cell);
			if (heap != null && !l.shared.contains(heap)) Stage.turn.accept(h, () -> what.accept(heap));
		}
	}

	// ---- shops

	/** A shop has opened on a floor that is there already. Everyone sees goods of their own. */
	public static void shopOpened() {
		Loot l = here();
		if (l == null) return;
		for (Heap heap : new ArrayList<>(l.shared)) {
			if (heap.type != Heap.Type.FOR_SALE) continue;
			l.nobody.remove(heap.pos);
			Find f = new Find(heap, false);
			l.finds.add(f);
			boolean first = true;
			for (Hero h : party()) {
				if (!l.views.containsKey(h.id())) continue; // they get it when they come
				l.deliver(l.view(h), h, f, first);
				first = false;
			}
		}
	}

	/** The shopkeeper is gone, and has taken along what the current hero saw. The same goes for everyone's goods. */
	public static void shopClosed() {
		Loot l = here();
		if (l == null) return;
		l.finds.removeIf(f -> f.heap.type == Heap.Type.FOR_SALE);
		for (View v : l.views.values()) for (Heap heap : v.valueList()) if (heap.type == Heap.Type.FOR_SALE) v.remove(heap.pos);
	}

	// ---- saving

	private static final String OPENED = "opened", LAID = "laid", FINDS = "finds", NEEDS = "needed", HEROES = "heroes", OWN = "own";

	Bundle store() {
		Bundle b = new Bundle();
		b.put(OPENED, opened);
		b.put(LAID, laid);
		b.put(FINDS, finds.stream().map(Find::heap).toList());
		boolean[] needed = new boolean[finds.size()];
		for (int i = 0; i < needed.length; i++) needed[i] = finds.get(i).needed;
		b.put(NEEDS, needed);
		b.put(HEROES, views.keySet().stream().mapToInt(i -> i).toArray());
		views.forEach((id, v) -> b.put(OWN + id, v.valueList().stream().filter(h -> !shared.contains(h)).toList()));
		return b;
	}

	/** A floor from a save. {@code b} is null in one from before everybody had their own; there all is shared. */
	Loot(Level level, Bundle b) {
		this.level = level;
		for (Heap heap : level.heaps.valueList()) nobody.put(heap.pos, heap);
		level.heaps = nobody;
		opened = b == null || b.getBoolean(OPENED);
		laid = b != null && b.getBoolean(LAID);
		if (b == null) return;
		boolean[] needed = b.getBooleanArray(NEEDS);
		int n = 0;
		for (Bundlable x : b.getCollection(FINDS)) finds.add(new Find((Heap) x, needed[n++]));
		for (int id : b.getIntArray(HEROES)) {
			View v = new View();
			for (Heap heap : shared) v.own(heap.pos, heap);
			for (Bundlable x : b.getCollection(OWN + id)) {
				if (!((Heap) x).isEmpty()) v.own(((Heap) x).pos, (Heap) x); // a page somebody has read is not there any more
			}
			views.put(id, v);
		}
	}
}
