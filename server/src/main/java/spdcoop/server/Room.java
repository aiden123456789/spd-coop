package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.watabou.utils.SparseArray;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Collection;
import java.io.IOException;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.WeakHashMap;
import spdcoop.api.Players;
import spdcoop.realtime.HeroInput;
import spdcoop.realtime.Owners;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtActor;
import spdcoop.realtime.RtHero;
import spdcoop.server.headless.Stage;
import spdcoop.server.headless.StoredItems;

/**
 * One floor of one run, running the real game rules with no window and on a clock of its own.
 * A room is stepped by {@link Server}, which swaps the room's globals in before the step and
 * takes them back afterwards - see {@code docs/05-room-runtime.md} for why.
 *
 * <p>Time is the window's own real-time engine, {@link RealTime}, on a clock that belongs to this
 * room. A swing, a wind-up and a walked tile therefore take exactly as long here as in solo play.
 *
 * <p>{@code Dungeon.hero} is not one hero per room but one per <em>turn</em>. Rule code reads
 * the static to find out who is acting, so {@link #heroFor} points it at the actor whose turn
 * is running - the actor itself if it is a hero, the hero it is buffing, or the nearest one.
 */
public final class Room {
	static {
		Players.here = () -> Stage.party != null ? Stage.party.get() : Dungeon.hero == null ? List.of() : List.of(Dungeon.hero);
		Players.as = (h, what) -> {
			if (Stage.turn == null || Dungeon.hero == h) what.run();
			else Stage.turn.accept(h, what);
		};
	}


	/** What the game keeps in statics because it knows only one hero. */
	static final class Purse {
		final QuickSlot slots = new QuickSlot();
		int gold, energy;
		/** How often this hero has found what enemies drop less and less of, and which artifacts they can still find. */
		int[] rare = Loot.counts();
		float[] artifacts = Generator.Category.ARTIFACT.defaultProbs.clone();
	}

	private static final Map<Hero, Purse> PURSES = new WeakHashMap<>();
	/** Whose purse is in the statics right now. */
	private static Purse out;

	static Purse purse(Hero h) { return PURSES.computeIfAbsent(h, x -> new Purse()); }

	private final int depth;
	private final int branch;
	private final Level level;
	private final List<Hero> heroes;
	private final Globals globals;
	private final Stands.Sink sink;
	private final RealTime.Clock clock;
	/** What has changed about the floor since the last beat, for the windows on it. */
	private final FloorNews news = new FloorNews();
	private final Loot loot;
	private final Wells wells;
	private final Refill refill;
	/** The boss of this floor has fallen. */
	private boolean slain;

	/**
	 * Builds a floor and puts {@code hero} on its entrance, with a stand-in for everything on it.
	 * The caller must have run {@code Dungeon.init()} at least once; this room's floor is
	 * generated from the game's current seed.
	 */
	public static Room create(int depth, int branch, Hero hero, Stands.Sink sink) {
		Dungeon.depth = depth;
		Dungeon.branch = branch;
		Globals.fresh();
		Dungeon.hero = hero;
		Loot.making();
		Level level = Dungeon.newLevel();
		Loot loot = new Loot(level);
		Dungeon.level = level;
		Stands.enter(level);
		hero.pos = spawn(level);
		hero.fieldOfView = new boolean[level.length()];
		Globals.fresh();
		Actor.init();
		level.addRespawner();
		Stands.standIns(level);
		return new Room(depth, branch, level, loot, hero, sink);
	}

	/**
	 * Where a hero arrives on a freshly generated floor: its entrance, when the rules can actually
	 * walk out of it, and otherwise the reachable cell closest to the entrance. A generated floor
	 * can leave its entrance in a pocket the corridors never joined to the rest of the level -
	 * observed on sewers at depths 1 and 2, where the entrance reaches a few dozen cells while the
	 * mobs and the exit sit a few hundred away. A hero sealed in one can neither swing nor be
	 * swung at, which is the whole point of a floor, so arrival is chosen by reachability rather
	 * than by convention. Level.invalidHeroPos() tests terrain flags and will not catch this.
	 */
	private static int spawn(Level level) {
		int entrance = level.entrance();
		LevelTransition exit = level.getTransition(LevelTransition.Type.REGULAR_EXIT);
		if (exit == null) return entrance;
		PathFinder.buildDistanceMap(exit.cell(), level.passable);
		if (PathFinder.distance[entrance] != Integer.MAX_VALUE) return entrance;
		int best = -1, gap = Integer.MAX_VALUE;
		for (int cell = 0; cell < level.length(); cell++) {
			if (!level.passable[cell] || PathFinder.distance[cell] == Integer.MAX_VALUE) continue;
			int d = level.distance(cell, entrance);
			if (d < gap) { gap = d; best = cell; }
		}
		return best < 0 ? entrance : best;
	}

	private Room(int depth, int branch, Level level, Loot loot, Hero hero, Stands.Sink sink) {
		this.depth = depth;
		this.branch = branch;
		this.level = level;
		this.loot = loot;
		wells = new Wells(level);
		if (hero != null) loot.show(hero);
		this.sink = sink;
		heroes = new ArrayList<>();
		if (hero != null) heroes.add(hero);
		refill = new Refill(loot);
		clock = RealTime.Clock.room(() -> heroes, this::turnOf);
		// Claimed last, so that it captures the actors Actor.init() has just registered.
		globals = new Globals(depth, branch, level, hero);
	}

	/** A fresh hero of the given class, ready to be put on a floor. */
	public static Hero hero(HeroClass cls) {
		Hero before = Dungeon.hero;
		QuickSlot slots = Dungeon.quickslot;
		Hero h = new Hero();
		Purse purse = new Purse();
		PURSES.put(h, purse);
		Dungeon.quickslot = purse.slots;
		// initHero dresses whatever the game thinks is the hero, so it has to be this one.
		Dungeon.hero = h;
		h.live();
		cls.initHero(h);
		Dungeon.hero = before;
		Dungeon.quickslot = slots;
		// Its player's own button and mode, so that players in one room do not share them.
		((RtHero) h).spdcoop$input(new HeroInput());
		return h;
	}

	// ---- duels

	/** The floor this one is a copy of, for a duel, or null. */
	private Room copied;
	boolean apart() { return copied != null; }

	/** Whether a duel with this enemy can be fought elsewhere. A boss belongs to its floor, as does whatever cannot move. */
	boolean lends(Mob foe) {
		return branch == 0 && !apart() && depth % 5 != 0 && !Char.hasProp(foe, Char.Property.BOSS) && !Char.hasProp(foe, Char.Property.BOSS_MINION)
				&& !Char.hasProp(foe, Char.Property.IMMOVABLE);
	}

	/** The same floor once more, with nobody and nothing on it. */
	Room copy() {
		byte[][] out = {null};
		withGlobals(() -> {
			var mobs = level.mobs;
			var blobs = level.blobs;
			var heaps = level.heaps;
			var plants = level.plants;
			level.mobs = new HashSet<>();
			level.blobs = new HashMap<>();
			level.heaps = new SparseArray<>();
			level.plants = new SparseArray<>();
			try {
				Bundle b = new Bundle();
				b.put(FLOOR, level);
				out[0] = Saves.bytes(b);
			} finally {
				level.mobs = mobs;
				level.blobs = blobs;
				level.heaps = heaps;
				level.plants = plants;
			}
		});
		try {
			Room room = restore(depth, branch, 0, out[0], sink);
			room.copied = this;
			return room;
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Takes a hero and an enemy off this floor, to {@link #join} another. */
	void part(Hero h, Collection<Mob> with) {
		kept = null;
		withHero(h, () -> {
			for (Mob m : with) {
				level.mobs.remove(m);
				Globals.take(m);
			}
			Globals.take(h);
			heroes.remove(h);
			if (!heroes.isEmpty()) globals.hero(heroes.get(0));
		});
	}

	/** The duel is over: ends what is left of it, and takes everybody off this floor. */
	List<Mob> ended(Hero h) {
		List<Mob> all = new ArrayList<>();
		withHero(h, () -> {
			Buff duel = h.buff(Challenge.DuelParticipant.class);
			if (duel != null) duel.detach();
			for (Mob m : level.mobs) if (m.isAlive() && Actor.chars().contains(m)) all.add(m);
		});
		part(h, all);
		return all;
	}

	/** Puts them on this floor, each where they were on the other, or on the nearest free tile. The hero goes first. */
	void join(Hero h, Collection<Mob> with) {
		kept = null;
		if (!heroes.contains(h)) heroes.add(h);
		h.fieldOfView = new boolean[level.length()];
		withHero(h, () -> {
			globals.hero(h);
			if (h.isAlive()) {
				int at = h.pos;
				h.pos = -1;
				h.pos = freeCell(at);
				Actor.add(h);
			} // or else they lie where they fell, and take no turns
			for (Mob m : with) {
				int at = m.pos;
				m.pos = -1;
				m.pos = freeCell(at);
				level.mobs.add(m);
				Actor.add(m);
				Globals.arrived(m);
			}
			Stands.standIns(level);
			if (h.isAlive()) settle(h);
		});
	}

	/** What lies on the floor of a duel goes to the floor it was a copy of. */
	void hand(Room to) {
		List<Hero> all = new ArrayList<>(to.heroes);
		to.withGlobals(() -> loot.moveTo(to.loot, all));
	}

	/** The heroes here, and those of the floor a duel was taken from. */
	private List<Hero> sharers() {
		if (copied == null) return heroes;
		List<Hero> all = new ArrayList<>(heroes);
		all.addAll(copied.heroes);
		return all;
	}

	/** Puts another hero on this floor beside the first, the way a second player joining does. */
	public Hero addHero(HeroClass cls) {
		globals.install();
		try {
			kept = null;
			Hero h = hero(cls), beside = null;
			for (Hero x : heroes) if (beside == null || !beside.isAlive()) beside = x;
			h.pos = freeCell(beside == null ? spawn(level) : beside.pos);
			h.fieldOfView = new boolean[level.length()];
			Actor.add(h);
			heroes.add(h);
			if (beside == null) globals.hero(h);
			Stands.standIn(h);
			return h;
		} finally {
			globals.harvest();
		}
	}

	/**
	 * Takes a hero off this floor who goes on to another, with the allies that would follow them in
	 * solo play. The next thing to happen must be {@link #arrive} on that floor: the game keeps the
	 * travelling allies in one place.
	 */
	void depart(Hero h, boolean alone) {
		withHero(h, () -> {
			// As in the game, how much of a floor was seen counts when somebody leaves it.
			Dungeon.updateLevelExplored();
			Mob.clearHeldAllies();
			if (!alone) {
				List<Mob> before = new ArrayList<>(level.mobs), stay = new ArrayList<>();
				for (Mob m : before) if (m.alignment == Char.Alignment.ALLY && leader(m) != h) stay.add(m);
				stay.forEach(level.mobs::remove);
				Mob.holdAllies(level);
				level.mobs.addAll(stay);
				for (Mob m : before) if (!level.mobs.contains(m)) Globals.take(m);
			}
			Globals.take(h);
			heroes.remove(h);
			if (!heroes.isEmpty()) globals.hero(heroes.get(0));
		});
	}

	/** Whom an ally goes with: the ghost with whoever carries its rose, any other with its own hero. */
	private Hero leader(Mob ally) {
		if (ally instanceof DriedRose.GhostHero && Owners.of(ally) == null) {
			for (Hero h : heroes) if (h.belongings.getItem(DriedRose.class) != null) return h;
		}
		return heroFor(ally);
	}

	/** Writes down what kind of floor this is. The game does that with the screen, which a host has not. */
	private void feeling() {
		if (branch != 0) return;
		Statistics.deepestFloor = Math.max(Statistics.deepestFloor, depth);
		Notes.Landmark l = switch (level.feeling) {
			case CHASM -> Notes.Landmark.CHASM_FLOOR;
			case WATER -> Notes.Landmark.WATER_FLOOR;
			case GRASS -> Notes.Landmark.GRASS_FLOOR;
			case DARK -> Notes.Landmark.DARK_FLOOR;
			case LARGE -> Notes.Landmark.LARGE_FLOOR;
			case TRAPS -> Notes.Landmark.TRAPS_FLOOR;
			case SECRETS -> Notes.Landmark.SECRETS_FLOOR;
			default -> null;
		};
		if (l != null) Notes.add(l, depth);
	}

	/** Puts a hero on this floor who left another by {@code trip}, and whoever came along. */
	void arrive(Hero h, Trip trip) {
		kept = null;
		if (!heroes.contains(h)) heroes.add(h);
		h.fieldOfView = new boolean[level.length()];
		withHero(h, () -> {
			globals.hero(h);
			feeling();
			if (!h.isAlive()) {
				// They lie where they fell, and take no turns.
				Globals.take(h);
				h.pos = trip.arrival(level);
				Stands.standIn(h);
				return;
			}
			Hero friend = null;
			for (Hero x : heroes) if (x != h && x.isAlive()) friend = x;
			// A boss closes the way in behind the first hero. Whoever comes later joins them inside.
			int at = level.locked && friend != null ? friend.pos : guarded(trip) ? level.entrance() : trip.arrival(level);
			h.pos = -1;
			h.pos = freeCell(at);
			AscensionChallenge ascent = h.buff(AscensionChallenge.class);
			if (ascent != null) {
				ascent.onLevelSwitch();
				// It clears the floor's list of creatures, which in solo play nothing else holds yet.
				for (Char c : new ArrayList<>(Actor.chars())) if (c instanceof Mob m && !level.mobs.contains(m)) Actor.remove(m);
			}
			Set<Mob> here = new HashSet<>(level.mobs);
			Mob.restoreAllies(level, h.pos);
			Actor.add(h);
			for (Mob m : level.mobs) {
				Actor.add(m);
				if (!here.contains(m)) Globals.arrived(m);
			}
			Stands.standIns(level);
			if (trip.fall()) Buff.affect(h, Chasm.Falling.class);
			settle(h);
		});
	}

	/** In a public dungeon the boss may be back, and whoever comes up from below would stand behind the door that he holds shut. */
	private boolean guarded(Trip trip) {
		return Rules.now().open() && Dungeon.bossLevel() && !slain && (trip.stairs() == LevelTransition.Type.REGULAR_EXIT || trip.stairs() == null && trip.cell() == -2);
	}

	boolean slain() { return slain; }

	/** Starts the current hero off where they stand now. */
	private void settle(Hero h) {
		Light light = h.buff(Light.class);
		h.viewDistance = light == null ? level.viewDistance : Math.max(Light.DISTANCE, level.viewDistance);
		h.curAction = h.lastAction = null;
		h.ready = false; // its first turn here makes it ready
		((RtHero) h).spdcoop$resetClocks();
		((RtHero) h).spdcoop$tapped(-1);
		Dungeon.observe();
	}

	/** The ways a fallen hero gets up. */
	enum Rise {
		/** By themselves, at the stairs. */
		STAIRS,
		/** A friend helped them, where they fell. */
		HELPED,
		/** By an ankh, whose window has marked what they keep. */
		ANKH,
		/** By a blessed ankh, where they fell and with everything. */
		BLESSED
	}

	/**
	 * Gets a fallen hero of this floor back on their feet. What they do not keep waits in a backpack
	 * where they fell, which works as after an ankh in the original. Nothing goes into a bag until that one is
	 * found, so a hero who falls again before that has nothing more to lose: the first backpack stays as it is.
	 *
	 * @param out whether an earlier backpack of theirs is still lying somewhere
	 * @param pack made if this fall leaves one, and returned then
	 */
	Backpack raise(Hero h, Rise how, boolean keepAll, boolean out, Backpack pack) {
		Backpack[] left = {null};
		withHero(h, () -> {
			int fell = h.pos;
			Reviving.cleanse(h);
			if (how == Rise.HELPED) {
				helped(h, out);
				return;
			}
			if (how == Rise.BLESSED) {
				helped(h, out);
				Reviving.bless(h);
				return;
			}
			boolean all = keepAll && how == Rise.STAIRS;
			for (Item i : h.belongings) {
				if (i != null && (all && !out || how == Rise.STAIRS && (i == h.belongings.weapon || i == h.belongings.armor))) i.keptThoughLostInvent = true;
			}
			for (Buff b : h.buffs()) ((RtActor) b).spdcoop$rtTime(0);
			((RtActor) h).spdcoop$rtTime(0);
			((RtActor) h).spdcoop$parked(false);
			h.resurrect();
			if (all && !out) {
				Buff lost = h.buff(LostInventory.class);
				if (lost != null) lost.detach();
				for (Item i : h.belongings) if (i != null) i.keptThoughLostInvent = false;
				h.updateHT(false);
			} else if (!all && !out) {
				level.drop(left[0] = pack, fell);
			}
			if (how != Rise.ANKH) h.HP = Math.max(1, h.HT / 2);
			LevelTransition stairs = level.getTransition(null);
			// Behind a boss's locked door there is no way back in from the stairs.
			h.pos = -1;
			h.pos = freeCell(level.locked || stairs == null ? fell : stairs.cell());
			stand(h);
		});
		return left[0];
	}

	/** A friend stands on the cell this hero lies on, so they get up beside it, with everything and as hungry as before. */
	private void helped(Hero h, boolean out) {
		Buff lost = h.buff(LostInventory.class);
		if (lost != null && !out) { // their backpack is gone from the dungeon
			lost.detach();
			for (Item i : h.belongings) if (i != null) i.keptThoughLostInvent = false;
		}
		int cell = Reviving.standing(level, h.pos);
		h.pos = cell < 0 ? freeCell(h.pos) : cell;
		((RtActor) h).spdcoop$rtTime(0);
		((RtActor) h).spdcoop$parked(false);
		h.HP = 1;
		stand(h);
		Reviving.wake(h);
		level.occupyCell(h);
	}

	private void stand(Hero h) {
		h.fieldOfView = new boolean[level.length()];
		level.heroFOV = h.fieldOfView;
		Actor.add(h);
		Stands.standIns(level);
		settle(h);
	}

	/** Why a friend cannot help up whoever lies here now, or null. */
	String blocked(int cell) {
		String[] why = {null};
		withGlobals(() -> why[0] = Reviving.blocked(level, cell));
		return why[0];
	}

	/** A floor can change under someone who lies there: a boss builds walls, the ground falls in. */
	void rest(Hero h) { h.pos = Reviving.resting(level, h.pos); }

	/** This hero is lost for good, and nobody will come for what is only theirs. */
	void forget(Hero h) {
		loot.forget(h);
		wells.forget(h);
		refill.forget(h);
		kept = null;
	}

	/** Whether this hero's backpack lies on this floor. */
	boolean holdsPack(Hero h) {
		for (Heap heap : level.heaps.valueList()) for (Item i : heap.items) if (i instanceof Backpack b && b.of(h)) return true;
		if (level instanceof StoredItems s) for (Item i : s.spdcoop$stored()) if (i instanceof Backpack b && b.of(h)) return true;
		return false;
	}

	// ---- saving ----

	private static final String FLOOR = "floor", LOOT = "loot", RARE = "rare", ARTIFACTS = "artifacts", GOLD = "gold", ENERGY = "energy", SLAIN = "slain";
	/** Times this floor broke, and steps it has gone well for since. */
	private int broke, well;
	/** After so many times it is made anew, or nobody could ever go on there. */
	private static final int TOO_OFTEN = 3, A_MINUTE = (int) (60 / RealTime.DT);
	private static final String BROKE = "broke";

	/** A rule broke here. True if the floor cannot be kept as it is. */
	boolean breaks() {
		kept = null;
		well = 0;
		if (++broke >= TOO_OFTEN) return true;
		try {
			save();
			return false;
		} catch (RuntimeException e) {
			return true; // it would keep the whole run from being saved
		} finally {
			kept = null;
		}
	}

	/** The save of a floor nobody is on. It stays right until somebody comes. */
	private byte[] kept;

	byte[] save() {
		if (kept != null) return kept;
		byte[][] out = {null};
		withGlobals(() -> {
			Bundle b = new Bundle();
			loot.showShared();
			wells.showShared();
			b.put(FLOOR, level);
			b.put(LOOT, loot.store());
			wells.store(b);
			b.put(SLAIN, slain);
			b.put(BROKE, broke);
			refill.store(b);
			out[0] = Saves.bytes(b);
		});
		if (heroes.isEmpty()) kept = out[0];
		return out[0];
	}

	/** The floor as it is saved in a run that {@code h} plays alone: there every clock starts at zero, and only their things lie there. */
	byte[] alone(Hero h) {
		byte[][] out = {null};
		withGlobals(() -> {
			float now = Actor.now();
			List<RtActor> parts = new ArrayList<>();
			for (Mob m : level.mobs) {
				parts.add((RtActor) m);
				for (Buff x : m.buffs()) parts.add((RtActor) x);
			}
			for (Actor a : level.blobs.values()) parts.add((RtActor) a);
			for (RtActor a : parts) a.spdcoop$rtTime(a.spdcoop$rtTime() - now);
			try {
				loot.show(h);
				wells.show(h);
				Bundle b = new Bundle();
				b.put(FLOOR, level);
				out[0] = Saves.bytes(b);
			} finally {
				for (RtActor a : parts) a.spdcoop$rtTime(a.spdcoop$rtTime() + now);
			}
		});
		return out[0];
	}

	/** This floor's clock, which its creatures' times count from. */
	float now() {
		float[] out = {0};
		withGlobals(() -> out[0] = Actor.now());
		return out[0];
	}

	/** A floor from a save, with nobody on it yet. */
	static Room restore(int depth, int branch, float now, byte[] data, Stands.Sink sink) throws IOException {
		Dungeon.depth = depth;
		Dungeon.branch = branch;
		Dungeon.level = null;
		Dungeon.hero = null;
		Globals.fresh();
		Bundle b = Saves.read(data);
		if (!(b.get(FLOOR) instanceof Level level)) throw new IOException("The saved game lacks a floor");
		Loot loot = new Loot(level, b.contains(LOOT) ? b.getBundle(LOOT) : null);
		Stands.enter(level);
		level.heroFOV = new boolean[level.length()];
		Globals.now(now);
		List<Actor> all = new ArrayList<>(level.mobs);
		all.addAll(level.blobs.values());
		for (Actor a : all) {
			a.clearTime(); // joining the queue adds the clock's time again
			Actor.add(a);
		}
		for (Mob m : level.mobs) m.restoreEnemy();
		level.addRespawner();
		Room room = new Room(depth, branch, level, loot, null, sink);
		room.slain = b.getBoolean(SLAIN); // older saves do not say, and older than public dungeons they are
		room.broke = b.contains(BROKE) ? b.getInt(BROKE) : 0;
		room.refill.restore(b);
		room.wells.restore(b);
		room.withGlobals(() -> Stands.standIns(level));
		return room;
	}

	/** Writes a hero and what only they own. {@code room} is the floor they are on, or null when they are away. */
	static void pack(Hero h, Room room, Bundle b) {
		Purse purse = PURSES.get(h);
		Runnable write = () -> {
			// Away heroes keep times without a clock in them, and so does the save.
			List<RtActor> parts = new ArrayList<>();
			parts.add((RtActor) h);
			for (Buff x : h.buffs()) parts.add((RtActor) x);
			float now = room == null || !h.isAlive() ? 0 : Actor.now(); // as do the fallen
			for (RtActor a : parts) a.spdcoop$rtTime(a.spdcoop$rtTime() - now);
			QuickSlot slots = Dungeon.quickslot;
			Dungeon.quickslot = purse.slots;
			try {
				b.put(Saves.ACTOR, h);
				purse.slots.storePlaceholders(b);
			} finally {
				Dungeon.quickslot = slots;
				for (RtActor a : parts) a.spdcoop$rtTime(a.spdcoop$rtTime() + now);
			}
		};
		if (room == null) write.run();
		else room.withGlobals(write);
		b.put(GOLD, purse.gold);
		b.put(ENERGY, purse.energy);
		b.put(RARE, purse.rare);
		b.put(ARTIFACTS, purse.artifacts);
	}

	static Hero unpack(Bundle b) throws IOException {
		Globals.fresh();
		Dungeon.hero = null;
		QuickSlot slots = Dungeon.quickslot;
		Purse purse = new Purse();
		Dungeon.quickslot = purse.slots;
		try {
			purse.slots.restorePlaceholders(b);
			if (!(b.get(Saves.ACTOR) instanceof Hero h)) throw new IOException("The saved game lacks a hero");
			purse.gold = b.getInt(GOLD);
			purse.energy = b.getInt(ENERGY);
			if (b.contains(RARE)) { // older saves have none
				purse.rare = b.getIntArray(RARE);
				purse.artifacts = b.getFloatArray(ARTIFACTS);
			}
			PURSES.put(h, purse);
			((RtHero) h).spdcoop$input(new HeroInput());
			return h;
		} finally {
			Dungeon.quickslot = slots;
		}
	}

	/** What was dropped down a chasm onto this floor lands, whether or not someone comes down after it. */
	private void fallen() {
		List<Item> items = branch == 0 ? Dungeon.droppedItems.get(depth) : null;
		if (items == null) return;
		Dungeon.droppedItems.remove(depth);
		for (Item i : items) {
			int cell = level.randomRespawnCell(null);
			if (cell == -1) cell = level.entrance();
			if (i instanceof Potion p) p.shatter(cell);
			else if (i instanceof Plant.Seed s && !Dungeon.isChallenged(Challenges.NO_HERBALISM)) level.plant(s, cell);
			else level.drop(i instanceof Honeypot pot ? pot.shatter(null, cell) : i, cell);
		}
	}

	/** {@link #withGlobals} with {@code h} as the hero the rules are about. */
	public void withHero(Hero h, Runnable what) {
		withGlobals(() -> {
			about(h);
			what.run();
		});
	}

	private Hero about(Hero h) {
		Dungeon.hero = h;
		putAway();
		out = PURSES.get(h);
		if (out != null) {
			Dungeon.quickslot = out.slots;
			Dungeon.gold = out.gold;
			Dungeon.energy = out.energy;
		}
		loot.show(h);
		wells.show(h);
		// The floor keeps one array for what "the hero" sees, and a hero adopts it on every turn. Each
		// must find their own there, or whoever looked last decides what everyone sees.
		if (h.fieldOfView != null) level.heroFOV = h.fieldOfView;
		return h;
	}

	/** Whatever the rules did to the gold and energy in play goes back to the hero it belongs to. */
	private static void putAway() {
		if (out == null) return;
		out.gold = Dungeon.gold;
		out.energy = Dungeon.energy;
		out = null;
	}

	/** Advances this room by one step of {@link RealTime#DT} and runs everything that comes due. */
	public void step() {
		withGlobals(() -> {
			// A mob spawned or a gas created mid-fight arrives without a stand-in; see Stands.
			Stands.standIns(level);
			if (!apart()) {
				fallen();
				// Whoever joins or leaves changes how soon the next enemy comes, also of the wait that has begun.
				level.addRespawner();
			}
			RealTime.tick();
			if (Rules.now().open() && !apart()) refill.step(level, heroes);
			if (broke > 0 && ++well >= A_MINUTE) broke = well = 0;
		});
	}

	/**
	 * Runs {@code what} with this room's floor current. Player input arrives between steps, and
	 * the rules it turns into - a move, an attack, a quest - read {@code Dungeon.level} and the
	 * actor queue, so they have to run inside the room rather than beside it.
	 */
	public void withGlobals(Runnable what) {
		globals.install();
		RealTime.Clock before = RealTime.use(clock);
		Stage.sink = sink;
		Stage.turn = this::turn;
		Stage.party = this::heroes;
		Stage.sharers = this::sharers;
		Stage.apart = apart();
		Stage.gather = this::gather;
		Stage.looted = refill::looted;
		Stage.slain = () -> slain = true;
		try {
			if (!heroes.isEmpty()) about(heroes.get(0));
			what.run();
		} finally {
			putAway();
			wells.showShared();
			Stage.sink = null;
			Stage.turn = null;
			Stage.party = null;
			Stage.sharers = null;
			Stage.apart = false;
			Stage.gather = null;
			Stage.looted = null;
			Stage.slain = null;
			RealTime.use(before);
			globals.harvest();
		}
	}

	private void turn(Hero h, Runnable what) {
		Hero was = Dungeon.hero;
		about(h);
		try {
			what.run();
		} finally {
			about(was);
		}
	}

	/** Points the rules at the hero {@code a}'s turn is about. */
	private Hero turnOf(Actor a) { return about(heroFor(a)); }

	/** Whether the rules can be about this hero: up, and at the keyboard. */
	private static boolean present(Hero h) { return h.isAlive() && !((RtHero) h).spdcoop$afk(); }

	/** A boss has rebuilt the floor. Heroes, standing or fallen, who cannot walk to {@code at} from where they are get a place near it. */
	private void gather(int at) {
		PathFinder.buildDistanceMap(at, level.passable);
		List<Hero> lost = new ArrayList<>();
		for (Hero h : heroes) if (PathFinder.distance[h.pos] == Integer.MAX_VALUE) lost.add(h);
		loot.gather(at);
		for (Hero h : lost) {
			h.pos = -1;
			h.pos = freeCell(at);
			if (h.sprite != null) h.sprite.place(h.pos);
			if (!h.isAlive()) continue;
			h.interrupt();
			((RtHero) h).spdcoop$tapped(-1);
			turn(h, Dungeon::observe);
		}
	}

	/**
	 * A hero who is back may find somebody else standing where they stood, or that a boss fight has begun behind a shut door.
	 *
	 * @return whether they were put into that fight, away from where they were
	 */
	boolean back(Hero h) {
		boolean[] joins = {false};
		withHero(h, () -> {
			int at = h.pos, fight = fightWithout(h);
			joins[0] = fight >= 0;
			h.pos = -1;
			h.pos = freeCell(joins[0] ? fight : at);
			if (joins[0]) {
				if (h.sprite != null) h.sprite.place(h.pos);
				h.interrupt();
				((RtHero) h).spdcoop$tapped(-1);
			}
			if (h.pos != at) level.occupyCell(h);
			Dungeon.observe();
		});
		return joins[0];
	}

	/** Where the fight is that has sealed this floor, if this hero cannot walk there: beside a friend in it, or else the boss. -1 if there is none. */
	private int fightWithout(Hero h) {
		if (!level.locked) return -1;
		int boss = -1;
		for (Mob m : level.mobs) if (boss < 0 && m.alignment == Char.Alignment.ENEMY && Char.hasProp(m, Char.Property.BOSS)) boss = m.pos;
		int at = boss;
		if (at < 0) for (Hero o : heroes) if (at < 0 && o != h && present(o)) at = o.pos; // the Tengu is gone for a while
		if (at < 0) return -1;
		PathFinder.buildDistanceMap(at, level.passable);
		if (PathFinder.distance[h.pos] != Integer.MAX_VALUE) return -1;
		Hero friend = null;
		for (Hero o : heroes) {
			if (o == h || PathFinder.distance[o.pos] == Integer.MAX_VALUE) continue;
			if (friend == null || present(o) && !present(friend)) friend = o;
		}
		return friend != null ? friend.pos : at;
	}

	private Hero heroFor(Actor a) {
		if (a instanceof Hero h) return h;
		if (a instanceof Buff b && b.target instanceof Hero h) return h;
		// An effect belongs to whoever put it there, and an ally to whoever called it. A foe has no side: it is after whoever is nearest.
		Hero owner = a instanceof Char c && c.alignment == Char.Alignment.ENEMY ? null : Owners.of(a);
		if (owner == null && a instanceof Buff b) owner = Owners.of(b.target);
		if (owner != null && (present(owner) || a instanceof Buff)) return owner;
		Hero best = heroes.get(0);
		if ((a instanceof Buff b ? b.target : a) instanceof Char c) {
			for (Hero h : heroes) if (present(h) && (!present(best) || nearer(c, h, best))) best = h;
		}
		return best;
	}

	/** A foe looks for the one hero of the game. One it cannot see, behind a wall or invisible, does not hide the others from it. */
	private boolean nearer(Char c, Hero h, Hero than) {
		if (looks(c) && sees(c, h) != sees(c, than)) return sees(c, h);
		return level.distance(c.pos, h.pos) < level.distance(c.pos, than.pos);
	}

	private static boolean looks(Char c) { return c instanceof Mob && c.alignment == Char.Alignment.ENEMY && c.fieldOfView != null; }

	private boolean sees(Char c, Hero h) { return h.invisible <= 0 && h.pos < c.fieldOfView.length && c.fieldOfView[h.pos]; }

	/**
	 * This cell, or the free one the fewest steps from it when somebody is there. The cells right
	 * beside a hero are often all taken: the start of a fight in a corner is a likely time to
	 * be joined. Traps and pits are not free cells. Never rock: a boss can rebuild the floor around
	 * a hero who lies there, so when the cell is impassable the nearest open floor stands in instead.
	 */
	private int freeCell(int at) {
		if (level.passable[at] && Actor.findChar(at) == null) return at;
		int best = -1;
		PathFinder.buildDistanceMap(at, level.passable);
		for (int cell = 0; cell < level.length(); cell++) {
			if (PathFinder.distance[cell] == Integer.MAX_VALUE || !level.passable[cell] || level.avoid[cell]) continue;
			if (cell == at || level.traps.get(cell) != null || Actor.findChar(cell) != null) continue;
			if (best < 0 || PathFinder.distance[cell] < PathFinder.distance[best]) best = cell;
		}
		if (best >= 0) return best;
		// Rock with no way through from here: the boss walled this cell off. Straight-line nearest
		// open floor beats standing forever inside stone nobody can reach.
		int fx = at % level.width(), fy = at / level.width(), near = -1, nd = Integer.MAX_VALUE;
		for (int cell = 0; cell < level.length(); cell++) {
			if (!level.passable[cell] || Actor.findChar(cell) != null) continue;
			int d = Math.abs(cell % level.width() - fx) + Math.abs(cell / level.width() - fy);
			if (d < nd) { nd = d; near = cell; }
		}
		return near < 0 ? at : near;
	}

	public int depth() { return depth; }
	public int branch() { return branch; }
	public Level level() { return level; }
	public FloorNews news() { return news; }

	/** What changed about the floor since the last call, or null. The wells are not among it: each hero has their own. */
	byte[] floorChanges() {
		byte[][] out = {null};
		withGlobals(() -> {
			wells.showShared();
			out[0] = news.changes(level);
		});
		return out[0];
	}

	/** Everything about the floor for a hero whose window has just arrived. */
	byte[] floorFor(Hero h) {
		byte[][] out = {null};
		withGlobals(() -> {
			wells.showShared();
			news.first(level);
			wells.show(h);
			out[0] = news.full(level);
		});
		return out[0];
	}

	/** What only this hero's window has to hear about the floor, or null. */
	byte[] floorNews(Hero h) {
		byte[][] out = {null};
		withHero(h, () -> out[0] = wells.news(h));
		return out[0];
	}
	/** The kinds of creature here that waited for an animation nobody finished. */
	public java.util.Set<String> abandoned() { return clock.abandoned(); }
	public Hero hero() { return heroes.get(0); }
	public List<Hero> heroes() { return List.copyOf(heroes); }
	public float clock() { return clock.world(); }
	/** Turns run so far, across every step. */
	public int actions() { return clock.turns(); }
	/** Actors pushed out for never spending a turn. */
	public int spins() { return clock.loopTrips(); }
}