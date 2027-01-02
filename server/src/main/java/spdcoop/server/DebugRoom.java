package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.Stylus;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.items.Torch;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.ScrollHolder;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfExperience;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.IntConsumer;
import spdcoop.api.Difficulty;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.Settings;

/**
 * The debug room: a game that begins on {@link DebugLevel} with heroes who have everything, for trying things out alone
 * or with friends. Its menu is made of the host's own windows, so it works with a mouse, keys or a controller. It is only
 * there in a game that was started with {@code spdcoop.debug}, and will be removed again.
 */
public final class DebugRoom {
	/** This process runs a debug room. */
	public static boolean on;

	/** What a player's window asks for. */
	public static final String MENU = "menu", RESET = "reset";

	private static final int PLUS = 10, LEVEL = 30, STRENGTH = 20, PAGE = 12;
	/** The floor whose strength those have that grow with the depth. */
	private static final int TOUGH = 10;
	/** Seconds until something that was taken from the store is there again. */
	private static final int RESTOCK = 5;

	private enum Mood {
		NORMAL("Normal"), ATTACK("Attack"), PASSIVE("Passive"), FROZEN("Frozen");

		final String label;

		Mood(String label) { this.label = label; }
	}

	private record Kind(String name, List<Class<? extends Mob>> mobs) {}

	private static final List<Kind> FOES = List.of(
			new Kind("Sewers", List.of(Rat.class, Albino.class, Gnoll.class, GnollExile.class, Snake.class, Slime.class, CausticSlime.class, Swarm.class, Crab.class, HermitCrab.class)),
			new Kind("Prison", List.of(Skeleton.class, Thief.class, Bandit.class, DM100.class, Guard.class, Necromancer.class, SpectralNecromancer.class)),
			new Kind("Caves", List.of(Bat.class, Brute.class, ArmoredBrute.class, Shaman.RedShaman.class, Shaman.BlueShaman.class, Shaman.PurpleShaman.class, Spinner.class, DM200.class, DM201.class)),
			new Kind("City", List.of(Ghoul.class, Elemental.FireElemental.class, Elemental.FrostElemental.class, Elemental.ShockElemental.class, Elemental.ChaosElemental.class, Warlock.class, Monk.class, Senior.class, Golem.class)),
			new Kind("Halls", List.of(RipperDemon.class, DemonSpawner.class, Succubus.class, Eye.class, Scorpio.class, Acidic.class)),
			new Kind("Special", List.of(FetidRat.class, GnollTrickster.class, GreatCrab.class, Goo.class, Wraith.class, TormentedSpirit.class, Bee.class, Mimic.class, GoldenMimic.class, EbonyMimic.class, Statue.class, ArmoredStatue.class, Piranha.class)));
	private static final int[] COUNTS = {1, 2, 3, 5, 10};
	private static final Map<String, Integer> FLOORS = new LinkedHashMap<>();
	static {
		FLOORS.put("Debug Room", 1);
		FLOORS.put("Floor 2", 2);
		FLOORS.put("5: Goo", 5);
		FLOORS.put("7: Prison", 7);
		FLOORS.put("10: Tengu", 10);
		FLOORS.put("12: Caves", 12);
		FLOORS.put("15: DM-300", 15);
		FLOORS.put("17: City", 17);
		FLOORS.put("20: Dwarf King", 20);
		FLOORS.put("22: Halls", 22);
		FLOORS.put("25: Yog-Dzewa", 25);
	}

	/** An effect to try, and how to get it. */
	private static final Map<String, java.util.function.Consumer<Char>> EFFECTS = new LinkedHashMap<>();
	private static void effect(String name, Class<? extends FlavourBuff> what, float turns) { EFFECTS.put(name, c -> Buff.affect(c, what, turns)); }
	static {
		EFFECTS.put("Burning", c -> Buff.affect(c, Burning.class).reignite(c));
		EFFECTS.put("Poison", c -> Buff.affect(c, Poison.class).set(10));
		EFFECTS.put("Bleeding", c -> Buff.affect(c, Bleeding.class).set(10));
		effect("Weakness", Weakness.class, 20);
		effect("Vulnerable", Vulnerable.class, 20);
		effect("Hex", Hex.class, 20);
		effect("Cripple", Cripple.class, 10);
		effect("Roots", Roots.class, 5);
		effect("Paralysis", Paralysis.class, 5);
		effect("Blindness", Blindness.class, 10);
		effect("Vertigo", Vertigo.class, 10);
		effect("Chill", Chill.class, 10);
		effect("Haste", Haste.class, 20);
		effect("Bless", Bless.class, 30);
		effect("Adrenaline", Adrenaline.class, 20);
		effect("Invisibility", Invisibility.class, 20);
		effect("Levitation", Levitation.class, 20);
		effect("Mind Vision", MindVision.class, 20);
	}

	private final GameServer server;
	/** Whether the enemies here go after nobody. */
	public static boolean passive;

	private Mood mood = Mood.NORMAL;
	private int count = 1;
	private boolean back, immortal, endless, instant = true;
	/** What was put into the arena, and comes back if the players want that. */
	private final List<Class<? extends Mob>> wanted = new ArrayList<>();
	private final Set<Mob> ours = Collections.newSetFromMap(new WeakHashMap<>());
	/** Foes that stand still because they were told to, and not by nature. */
	private final Set<Mob> stilled = Collections.newSetFromMap(new WeakHashMap<>());
	/** Those who stay where they are and still attack. */
	private final Set<Mob> held = Collections.newSetFromMap(new WeakHashMap<>());
	/** The floor that has its items and plants, and since when a shelf is empty. */
	private Level stocked;
	private final Map<Integer, Long> empty = new java.util.HashMap<>();
	private List<Class<?>> store;
	private long looked;

	DebugRoom(GameServer server) {
		this.server = server;
		passive = false;
	}

	// ---- the heroes

	/** Everything a new hero gets. Call it with that hero current. */
	void outfit(Hero h) {
		while (h.lvl < LEVEL) h.earnExp(h.maxExp() - h.exp, PotionOfExperience.class);
		h.exp = 0;
		h.STR = STRENGTH;
		h.HTBoost += 20 + 5 * (LEVEL - 1); // twice what they would have
		h.updateHT(true);
		h.HP = h.HT;
		for (Item i : new ArrayList<>(all(h))) better(i);
		for (Item i : List.of(new VelvetPouch(), new ScrollHolder(), new PotionBandolier(), new MagicalHolster())) if (h.belongings.getItem(i.getClass()) == null) i.collect(h.belongings.backpack);
		for (Item i : List.of(new TengusMask(), new KingsCrown(), new PotionOfDivineInspiration(), new PotionOfHealing().quantity(10), new ScrollOfUpgrade().quantity(20), new Food().quantity(5))) {
			i.identify();
			i.collect(h.belongings.backpack);
		}
		Waterskin water = h.belongings.getItem(Waterskin.class);
		if (water != null) water.fill();
		charge(h);
	}

	/** For whoever has just come in with a new hero. */
	static String welcome() {
		return GLog.POSITIVE + ("You are level " + LEVEL + " with twice the health. Your mask and crown choose your subclass and armor ability. More is under Debug Menu in the game's menu, where you also find Settings.");
	}

	private static List<Item> all(Hero h) {
		List<Item> out = new ArrayList<>();
		for (Item i : h.belongings) if (i != null) out.add(i);
		return out;
	}

	/** As good as somebody has it at the end of a run. */
	private static Item better(Item i) {
		i.cursed = false;
		if (i instanceof Artifact a) {
			int cap = (Integer) read(a, "levelCap");
			while (a.level() < cap) a.upgrade();
		} else if (i instanceof Trinket t) while (t.level() < 3) t.upgrade();
		else if (i instanceof Weapon || i instanceof Armor || i instanceof Ring || i instanceof Wand) {
			i.upgrade(PLUS - i.level());
		} else if (i.stackable) i.quantity(10);
		if (i instanceof MissileWeapon) i.quantity(5);
		i.identify();
		return i;
	}

	/** Fills up whatever abilities cost. */
	private static void charge(Hero h) {
		for (Item i : all(h)) {
			if (i instanceof Wand w) w.curCharges = w.maxCharges;
			if (i instanceof MagesStaff s) s.gainCharge(100);
		}
		instant(h);
		Hunger food = h.buff(Hunger.class);
		if (food != null) food.satisfy(Hunger.STARVING);
	}

	/** Fills up what is full again as soon as it was used: artifacts, the armor of a hero with a crown, a duelist's weapon and a monk's energy. */
	private static void instant(Hero h) {
		artifacts(h);
		for (Item i : all(h)) if (i instanceof ClassArmor a && a.charge < 100) {
			a.charge = 100;
			Item.updateQuickslot();
		}
		MeleeWeapon.Charger blade = h.buff(MeleeWeapon.Charger.class);
		if (blade != null && blade.charges < blade.chargeCap()) {
			blade.charges = blade.chargeCap();
			Item.updateQuickslot();
		}
		if (h.subClass == HeroSubClass.MONK) {
			MonkEnergy monk = Buff.affect(h, MonkEnergy.class);
			monk.energy = Math.max(monk.energy, monk.energyCap());
		}
	}

	/** Fills up every artifact, but not while its effect goes on: a cloak or an hourglass runs out as always, and is full after that. */
	private static void artifacts(Hero h) {
		for (Item i : all(h)) {
			if (!(i instanceof Artifact a) || read(a, "activeBuff") != null) continue;
			int full = (Integer) read(a, "chargeCap");
			// These two have no cap of their own.
			if (a instanceof EtherealChains) full = 5 + 2 * a.level();
			else if (a instanceof AlchemistsToolkit) full = 100;
			if ((Integer) read(a, "charge") >= full) continue;
			write(a, "charge", full);
			Item.updateQuickslot();
		}
	}

	private static Field field(Object o, String name) {
		for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
			try {
				Field f = c.getDeclaredField(name);
				f.setAccessible(true);
				return f;
			} catch (NoSuchFieldException e) {
				// it is the parent's
			}
		}
		throw new IllegalStateException("no " + name + " in " + o.getClass());
	}

	private static Object read(Object o, String name) {
		try {
			return field(o, name).get(o);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void write(Object o, String name, Object value) {
		try {
			field(o, name).set(o, value);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	// ---- between two beats

	/** Call it after every step, with no floor current. */
	void beat(long now) {
		boolean second = now - looked >= 1000;
		if (second) looked = now;
		for (Lobby.Slot slot : server.lobby().slots()) {
			if (slot.size() == 0) continue;
			Room room = slot.room();
			room.withGlobals(() -> {
				if (Dungeon.level instanceof DebugLevel && !room.apart()) {
					if (stocked != Dungeon.level) stock();
					else if (second) restock(now);
					if (second && back) fill();
				}
				for (Mob m : new ArrayList<>(Dungeon.level.mobs)) if (m.alignment == Char.Alignment.ENEMY && !(m instanceof DebugDummy)) steer(m, slot.heroes());
			});
			for (Hero h : slot.heroes()) {
				if (!h.isAlive()) continue;
				if (immortal && h.HP < h.HT) h.HP = Math.min(h.HT, h.HP + Math.max(1, h.HP < h.HT / 2 ? h.HT : h.HT / 40));
				if (instant) room.withHero(h, () -> instant(h));
				if (endless && second) room.withHero(h, () -> charge(h));
			}
		}
	}

	private void steer(Mob m, List<Hero> heroes) {
		if (mood != Mood.ATTACK && held.remove(m)) m.rooted = m.buff(Roots.class) != null;
		if (mood == Mood.FROZEN) {
			if (m.state != m.PASSIVE) stilled.add(m);
			m.state = m.PASSIVE;
			// Some have moves of their own that do not ask what state they are in.
			if ((ownMoves(m) || !stilled.contains(m)) && m.cooldown() < 0.5f) write(m, "time", (Float) read(m, "time") + 1f);
			return;
		}
		if (stilled.remove(m)) m.state = m.WANDERING;
		if (mood == Mood.NORMAL || m.state == m.FLEEING || m.state == m.PASSIVE && Char.hasProp(m, Char.Property.IMMOVABLE)) return;
		if (mood == Mood.PASSIVE) {
			m.state = m.WANDERING;
			return;
		}
		// As if they stood in roots, which hold their feet and not their arms.
		held.add(m);
		m.rooted = true;
		if (m.state == m.HUNTING) return;
		m.state = m.WANDERING;
		for (Hero h : heroes) if (h.isAlive() && h.invisible <= 0 && m.fieldOfView != null && m.fieldOfView.length == Dungeon.level.length() && m.fieldOfView[h.pos]) {
			m.aggro(h);
			return;
		}
	}

	private static boolean ownMoves(Mob m) {
		for (Class<?> c = m.getClass(); c != Mob.class; c = c.getSuperclass()) {
			try {
				c.getDeclaredMethod("act");
				return true;
			} catch (NoSuchMethodException e) {
				// look further up
			}
		}
		return false;
	}

	/** Puts one of everything on the shelves, and a plant of each kind in the garden. Call it with the floor current. */
	private void stock() {
		stocked = Dungeon.level;
		empty.clear();
		List<Integer> shelves = DebugLevel.shelves(), beds = DebugLevel.beds();
		List<Class<?>> all = store();
		for (int i = 0; i < all.size() && i < shelves.size(); i++) lay(all.get(i), shelves.get(i));
		int n = 0;
		for (Class<?> seed : Catalog.SEEDS.items()) if (n < beds.size()) Dungeon.level.plant((Plant.Seed) Reflection.newInstance(seed), beds.get(n++));
		fill();
	}

	private void lay(Class<?> what, int cell) {
		Item i = make(what);
		if (i == null) return;
		Heap heap = Dungeon.level.drop(i, cell);
		heap.type = Heap.Type.HEAP;
	}

	private void restock(long now) {
		List<Integer> shelves = DebugLevel.shelves();
		List<Class<?>> all = store();
		for (int i = 0; i < all.size() && i < shelves.size(); i++) {
			int cell = shelves.get(i);
			if (Dungeon.level.heaps.get(cell) != null) empty.remove(cell);
			else if (now - empty.computeIfAbsent(cell, c -> now) >= RESTOCK * 1000 && Actor.findChar(cell) == null) {
				lay(all.get(i), cell);
				empty.remove(cell);
			}
		}
	}

	/** All of the store, in the order of the shelves. */
	private List<Class<?>> store() {
		if (store != null) return store;
		store = new ArrayList<>();
		for (List<Class<?>> each : goods().values()) store.addAll(each);
		return store;
	}

	private static Map<String, List<Class<?>>> goods() {
		Map<String, List<Class<?>>> out = new LinkedHashMap<>();
		out.put("Weapons", new ArrayList<>(Catalog.MELEE_WEAPONS.items()));
		out.put("Thrown", new ArrayList<>(Catalog.THROWN_WEAPONS.items()));
		out.put("Darts", new ArrayList<>(Catalog.TIPPED_DARTS.items()));
		out.put("Armor", new ArrayList<>(Catalog.ARMOR.items()));
		out.get("Armor").removeIf(ClassArmor.class::isAssignableFrom);
		out.put("Wands", new ArrayList<>(Catalog.WANDS.items()));
		out.put("Rings", new ArrayList<>(Catalog.RINGS.items()));
		out.put("Artifacts", new ArrayList<>(Catalog.ARTIFACTS.items()));
		out.put("Trinkets", new ArrayList<>(Catalog.TRINKETS.items()));
		out.put("Potions", new ArrayList<>(Catalog.POTIONS.items()));
		out.put("Exotic Potions", new ArrayList<>(Catalog.EXOTIC_POTIONS.items()));
		out.put("Brews", new ArrayList<>(Catalog.BREWS_ELIXIRS.items()));
		out.put("Scrolls", new ArrayList<>(Catalog.SCROLLS.items()));
		out.put("Exotic Scrolls", new ArrayList<>(Catalog.EXOTIC_SCROLLS.items()));
		out.put("Spells", new ArrayList<>(Catalog.SPELLS.items()));
		out.put("Stones", new ArrayList<>(Catalog.STONES.items()));
		out.put("Seeds", new ArrayList<>(Catalog.SEEDS.items()));
		out.put("Bombs", new ArrayList<>(Catalog.BOMBS.items()));
		out.put("Food", new ArrayList<>(Catalog.FOOD.items()));
		out.put("Other", new ArrayList<>(List.of(TengusMask.class, KingsCrown.class, Ankh.class, Honeypot.class, Torch.class, Stylus.class)));
		return out;
	}

	private static Item make(Class<?> what) {
		Item i = (Item) Reflection.newInstance(what);
		return i == null ? null : better(i);
	}

	// ---- the enemies

	/** Puts back whoever is missing. Call it with the debug floor current. */
	private void fill() {
		List<Class<?>> here = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs) if (ours.contains(m) && m.isAlive()) here.add(m.getClass());
		for (Lobby.Slot s : server.lobby().slots()) if (s.duel() && s.foe.isAlive()) here.add(s.foe.getClass());
		for (Class<? extends Mob> c : wanted) if (!here.remove(c)) spawn(c);
	}

	/** On the debug floor in the arena, and anywhere else near the current hero. */
	private boolean spawn(Class<? extends Mob> what) {
		Mob m = Reflection.newInstance(what);
		if (m == null) return false;
		Level level = Dungeon.level;
		boolean arena = level instanceof DebugLevel;
		if (!arena) PathFinder.buildDistanceMap(Dungeon.hero.pos, level.passable, 8);
		List<Integer> cells = new ArrayList<>(), wet = new ArrayList<>();
		for (int c = 0; c < level.length(); c++) {
			if (Actor.findChar(c) != null || !level.passable[c] || level.solid[c] || level.traps.get(c) != null) continue;
			boolean close = false;
			for (Hero h : server.lobby().slots().stream().filter(s -> s.room().level() == level).flatMap(s -> s.heroes().stream()).toList()) close |= level.distance(c, h.pos) < 3;
			if (close) continue;
			if (arena && c % level.width() >= 17 && c % level.width() <= 19 && c / level.width() >= 14 && c / level.width() <= 16) wet.add(c);
			if (arena ? DebugLevel.arena(c) : PathFinder.distance[c] != Integer.MAX_VALUE) cells.add(c);
		}
		if (m instanceof Piranha && !wet.isEmpty()) cells = wet;
		if (cells.isEmpty()) return false;
		m.pos = Random.element(cells);
		if (!(m instanceof DebugDummy) && !(m instanceof Mimic) && !(m instanceof Statue) && m.state != m.PASSIVE) m.state = m.WANDERING;
		// What the game does for these when it makes them.
		if (m instanceof Statue s) s.createWeapon(false);
		if (m instanceof Mimic x) x.setLevel(TOUGH);
		if (m instanceof Wraith w) w.adjustStats(TOUGH);
		if (m instanceof Bee b) b.spawn(TOUGH);
		m.HP = m.HT;
		m.maxLvl = -2; // nobody needs its loot
		ours.add(m);
		GameScene.add(m);
		level.occupyCell(m);
		return true;
	}

	private void clear() {
		for (Mob m : new ArrayList<>(Dungeon.level.mobs)) if (m.alignment == Char.Alignment.ENEMY) {
			m.EXP = 0;
			m.HP = 0;
			m.destroy();
			if (m.sprite != null) m.sprite.killAndErase();
		}
	}

	// ---- the menu, with the hero current whose player opened it

	private static void ask(String title, String text, List<String> labels, IntConsumer pick) {
		GameScene.show(new WndOptions(title, text, labels.toArray(new String[0])) {
			@Override protected void onSelect(int i) { if (i >= 0 && i < labels.size()) pick.accept(i); }
		});
	}

	/** Buttons that each do something of their own. */
	private static final class Menu {
		final List<String> labels = new ArrayList<>();
		final List<Runnable> what = new ArrayList<>();

		Menu add(String label, Runnable run) {
			labels.add(label);
			what.add(run);
			return this;
		}

		void show(String title, String text) { ask(title, text, labels, i -> what.get(i).run()); }
	}

	/** A long list, a page at a time. {@code before} is where Back leads. */
	private static <T> void pages(String title, List<T> all, int from, java.util.function.Function<T, String> name, Runnable before, java.util.function.BiConsumer<T, Integer> pick) {
		Menu m = new Menu();
		for (T t : all.subList(from, Math.min(all.size(), from + PAGE))) m.add(name.apply(t), () -> pick.accept(t, from));
		if (all.size() > PAGE) m.add("More", () -> pages(title, all, from + PAGE < all.size() ? from + PAGE : 0, name, before, pick));
		m.add("Back", before).show(title, "");
	}

	void open(String what) {
		if (what.equals(RESET)) server.renew(Dungeon.hero);
		else menu();
	}

	private void menu() {
		new Menu().add("Enemies", this::enemies).add("My Hero", this::hero).add("Items", this::items).add("Effects", this::effects)
				.add("Change Character", this::characters).add("Go to a Floor", this::floors)
				.add("Reset This Room", () -> server.renew(Dungeon.hero)).add("Cheats", this::cheats)
				.show("Debug Menu", "Everything here is for this debug room only.");
	}

	private void enemies() {
		int here = 0;
		for (Mob m : Dungeon.level.mobs) if (m.alignment == Char.Alignment.ENEMY) here++;
		Menu m = new Menu().add("Add Enemies", this::regions)
				.add("How Many: " + count, () -> {
					int at = 0;
					for (int i = 0; i < COUNTS.length; i++) if (COUNTS[i] == count) at = i;
					count = COUNTS[(at + 1) % COUNTS.length];
					enemies();
				})
				.add("Mode: " + mood.label, () -> {
					mood = Mood.values()[(mood.ordinal() + 1) % Mood.values().length];
					passive = mood == Mood.PASSIVE;
					enemies();
				})
				.add("Come Back: " + (back ? "On" : "Off"), () -> {
					back = !back;
					enemies();
				})
				.add("Training Dummy", () -> add(DebugDummy.class, 1, this::enemies))
				.add("Remove All", () -> {
					wanted.clear();
					clear();
					enemies();
				})
				.add("Back", this::menu);
		// Always as many lines, or the buttons would move under the mouse.
		m.show("Enemies", "On this floor: " + here + ". In the debug room they appear in the arena, through the door on the right.\n"
				+ "_Normal_: as in the game. _Attack_: they stand still and attack. _Passive_: they walk around and never go after you. _Frozen_: they cannot move or attack.");
	}

	private void add(Class<? extends Mob> what, int n, Runnable then) {
		int put = 0;
		for (int i = 0; i < n; i++) if (spawn(what)) {
			put++;
			if (Dungeon.level instanceof DebugLevel) wanted.add(what);
		}
		if (put < n) GLog.w("There is no room for more.");
		then.run();
	}

	private void regions() {
		Menu m = new Menu();
		for (Kind k : FOES) m.add(k.name, () -> kinds(k));
		m.add("Back", this::enemies).show("Add Enemies", "Bosses are on their own floors, under Go to a Floor. Goo is with the special ones.");
	}

	private void kinds(Kind k) {
		Menu m = new Menu();
		for (Class<? extends Mob> c : k.mobs) m.add(name(c), () -> add(c, count, () -> kinds(k)));
		m.add("Back", this::regions).show(k.name, "Each press adds " + count + ".");
	}

	private static String name(Class<? extends Mob> c) {
		if (c == Shaman.RedShaman.class) return "Red Shaman";
		if (c == Shaman.BlueShaman.class) return "Blue Shaman";
		if (c == Shaman.PurpleShaman.class) return "Purple Shaman";
		return Messages.titleCase(Messages.get(c, "name"));
	}

	private void characters() {
		Menu m = new Menu();
		for (HeroClass c : HeroClass.values()) m.add(Messages.titleCase(c.title()), () -> server.anew(Dungeon.hero, c));
		m.add("Back", this::menu).show("Change Character", "You start over in the debug room with everything a new hero gets. What you carry is gone.");
	}

	/** The hero lies there. Whoever closes this is asked again. */
	void fallen(Hero h, HeroClass was) {
		Menu m = new Menu().add("Respawn", () -> server.anew(h, was));
		for (HeroClass c : HeroClass.values()) if (c != was) m.add("As " + Messages.titleCase(c.title()), () -> server.anew(h, c));
		m.show("You Have Fallen", "You start over with a new hero and can choose everything again. Until you do, a friend can help you up.");
	}

	private void hero() {
		Hero h = Dungeon.hero;
		new Menu().add("Heal", () -> {
			h.HP = h.HT;
			hero();
		}).add("Clear Effects", () -> {
			for (Buff b : new ArrayList<>(h.buffs())) if (b.type != Buff.buffType.NEUTRAL && !(b instanceof Combo)) b.detach();
			hero();
		}).add("Refill Charges", () -> {
			charge(h);
			hero();
		}).add("Subclass", this::subclass).add("Armor Ability", this::ability).add("Reset Talents", () -> {
			talents(h, false);
			hero();
		}).add("Max All Talents", () -> {
			talents(h, true);
			hero();
		}).add("Back", this::menu).show("My Hero", Messages.titleCase(h.className()) + (h.armorAbility == null ? "" : ", " + Messages.titleCase(h.armorAbility.name())) + ". Max All Talents fills every talent, which is more than a real hero can have.");
	}

	private static void talents(Hero h, boolean full) {
		h.talents.clear();
		Talent.initClassTalents(h);
		Talent.initSubclassTalents(h);
		Talent.initArmorTalents(h);
		if (!full) return;
		for (LinkedHashMap<Talent, Integer> tier : h.talents) for (Talent t : new ArrayList<>(tier.keySet())) while (h.pointsInTalent(t) < t.maxPoints()) h.upgradeTalent(t);
	}

	private void subclass() {
		Hero h = Dungeon.hero;
		Menu m = new Menu();
		for (HeroSubClass s : h.heroClass.subClasses()) m.add(Messages.titleCase(s.title()), () -> {
			h.subClass = s;
			talents(h, false);
			hero();
		});
		m.add("Back", this::hero).show("Subclass", "Your talents start over with it.");
	}

	private void ability() {
		Hero h = Dungeon.hero;
		List<ArmorAbility> all = new ArrayList<>(List.of(h.heroClass.armorAbilities()));
		all.add(new Ratmogrify());
		Menu m = new Menu();
		for (ArmorAbility a : all) m.add(Messages.titleCase(a.name()), () -> {
			if (h.belongings.armor == null) {
				GLog.w("Put on some armor first.");
				return;
			}
			if (!(h.belongings.armor instanceof ClassArmor)) {
				ClassArmor worn = ClassArmor.upgrade(h, h.belongings.armor);
				h.belongings.armor = worn;
				worn.activate(h);
			}
			((ClassArmor) h.belongings.armor).charge = 100;
			h.armorAbility = a;
			talents(h, false);
			hero();
		});
		m.add("Back", this::hero).show("Armor Ability", "Your talents start over with it.");
	}

	private void items() { items(0); }

	private void items(int from) {
		Map<String, List<Class<?>>> goods = goods();
		List<String> names = new ArrayList<>(List.of("Enchant Weapon", "Glyph on Armor"));
		names.addAll(goods.keySet());
		pages("Items", names, from, n -> n, this::menu, (n, page) -> {
			if (n.equals("Enchant Weapon")) enchant(0);
			else if (n.equals("Glyph on Armor")) glyph(0);
			else goods(n, goods.get(n), 0, () -> items(page));
		});
	}

	private void goods(String name, List<Class<?>> all, int from, Runnable before) {
		pages(name, all, from, c -> Messages.titleCase(((Item) Reflection.newInstance(c)).trueName()), before, (c, page) -> {
			Item i = make(c);
			if (!i.collect(Dungeon.hero.belongings.backpack)) Dungeon.level.drop(i, Dungeon.hero.pos);
			GLog.i("You have " + i.name() + ".");
			goods(name, all, page, before);
		});
	}

	private void enchant(int from) {
		pages("Enchant Weapon", new ArrayList<>(Catalog.ENCHANTMENTS.items()), from, c -> Messages.titleCase(((Weapon.Enchantment) Reflection.newInstance(c)).name()), this::items, (c, page) -> {
			if (Dungeon.hero.belongings.weapon instanceof Weapon w) w.enchant((Weapon.Enchantment) Reflection.newInstance(c));
			else GLog.w("Hold a weapon first.");
			enchant(page);
		});
	}

	private void glyph(int from) {
		pages("Glyph on Armor", new ArrayList<>(Catalog.GLYPHS.items()), from, c -> Messages.titleCase(((Armor.Glyph) Reflection.newInstance(c)).name()), this::items, (c, page) -> {
			if (Dungeon.hero.belongings.armor != null) Dungeon.hero.belongings.armor.inscribe((Armor.Glyph) Reflection.newInstance(c));
			else GLog.w("Put on some armor first.");
			glyph(page);
		});
	}

	private void effects() { effects(0); }

	private void effects(int from) {
		pages("Effects on You", new ArrayList<>(EFFECTS.keySet()), from, n -> n, this::menu, (n, page) -> {
			EFFECTS.get(n).accept(Dungeon.hero);
			effects(page);
		});
	}

	private void floors() {
		Menu m = new Menu();
		FLOORS.forEach((name, depth) -> m.add(name, () -> server.send(Dungeon.hero, new Trip(depth, 0, LevelTransition.Type.REGULAR_ENTRANCE, -1, false, false, false))));
		m.add("Bring Everyone Here", () -> server.gather(Dungeon.hero)).add("Back", this::menu)
				.show("Go to a Floor", "Only you go. Reset This Room also makes a boss come back on its floor.");
	}

	private void cheats() {
		new Menu().add("Cannot Fall: " + (immortal ? "On" : "Off"), () -> {
			immortal = !immortal;
			cheats();
		}).add("Instant Recharge: " + (instant ? "On" : "Off"), () -> {
			instant = !instant;
			cheats();
		}).add("Endless Charges: " + (endless ? "On" : "Off"), () -> {
			endless = !endless;
			cheats();
		}).add("Difficulty: " + Settings.difficulty().label, () -> {
			Difficulty[] all = Difficulty.values();
			Settings.difficulty(all[(Settings.difficulty().ordinal() + 1) % all.length]);
			cheats();
		}).add("Back", this::menu).show("Cheats", "These count for everybody. Without health nobody falls while Cannot Fall is on, unless one blow takes it all. Instant Recharge fills artifacts, hero armor, the duelist's weapon charges and the monk's energy as soon as they were used. Endless Charges also fills wands and hunger, every second.");
	}
}
