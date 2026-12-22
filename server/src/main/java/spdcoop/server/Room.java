package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.watabou.utils.PathFinder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import spdcoop.realtime.HeroInput;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtHero;
import spdcoop.server.headless.Stage;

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

	/** What the game keeps in statics because it knows only one hero. */
	private static final class Purse {
		final QuickSlot slots = new QuickSlot();
		int gold, energy;
	}

	private static final Map<Hero, Purse> PURSES = new WeakHashMap<>();
	/** Whose purse is in the statics right now. */
	private static Purse out;

	private final int depth;
	private final int branch;
	private final Level level;
	private final List<Hero> heroes;
	private final Globals globals;
	private final Stands.Sink sink;
	private final RealTime.Clock clock;
	/** What has changed about the floor since the last beat, for the windows on it. */
	private final FloorNews news = new FloorNews();

	/**
	 * Builds a floor and puts {@code hero} on its entrance, with a stand-in for everything on it.
	 * The caller must have run {@code Dungeon.init()} at least once; this room's floor is
	 * generated from the game's current seed.
	 */
	public static Room create(int depth, int branch, Hero hero, Stands.Sink sink) {
		Dungeon.depth = depth;
		Dungeon.branch = branch;
		Globals.fresh();
		Level level = Dungeon.newLevel();
		Dungeon.level = level;
		Stands.enter(level);
		Dungeon.hero = hero;
		hero.pos = spawn(level);
		hero.fieldOfView = new boolean[level.length()];
		Globals.fresh();
		Actor.init();
		Stands.standIns(level);
		return new Room(depth, branch, level, hero, sink);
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

	private Room(int depth, int branch, Level level, Hero hero, Stands.Sink sink) {
		this.depth = depth;
		this.branch = branch;
		this.level = level;
		this.sink = sink;
		heroes = new ArrayList<>(List.of(hero));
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

	/** Puts another hero on this floor beside the first, the way a second player joining does. */
	public Hero addHero(HeroClass cls) {
		globals.install();
		try {
			Hero h = hero(cls);
			h.pos = joinCell();
			h.fieldOfView = new boolean[level.length()];
			Actor.add(h);
			heroes.add(h);
			Stands.standIn(h);
			return h;
		} finally {
			globals.harvest();
		}
	}

	/** Takes a hero whose player left off this floor. At least one other hero must be on it. */
	public void removeHero(Hero h) {
		withGlobals(() -> {
			if (!heroes.remove(h)) return;
			globals.hero(heroes.get(0));
			Actor.remove(h);
			Dungeon.hero = heroes.get(0);
		});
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
			RealTime.tick();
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
		try {
			about(heroes.get(0));
			what.run();
		} finally {
			putAway();
			Stage.sink = null;
			RealTime.use(before);
			globals.harvest();
		}
	}

	/** Points the rules at the hero {@code a}'s turn is about. */
	private Hero turnOf(Actor a) { return about(heroFor(a)); }

	private Hero heroFor(Actor a) {
		if (a instanceof Hero h) return h;
		if (a instanceof Buff b && b.target instanceof Hero h) return h;
		Hero best = heroes.get(0);
		if (a instanceof Char c) {
			for (Hero h : heroes) {
				if (h.isAlive() && (!best.isAlive() || level.distance(c.pos, h.pos) < level.distance(c.pos, best.pos))) {
					best = h;
				}
			}
		}
		return best;
	}

	/**
	 * The free cell the fewest steps from the first hero, for a joining player. The cells right
	 * beside that hero are often all taken: the start of a fight in a corner is a likely time to
	 * be joined. Traps and pits are not free cells.
	 */
	private int joinCell() {
		int at = heroes.get(0).pos, best = -1;
		PathFinder.buildDistanceMap(at, level.passable);
		for (int cell = 0; cell < level.length(); cell++) {
			if (PathFinder.distance[cell] == Integer.MAX_VALUE || !level.passable[cell] || level.avoid[cell]) continue;
			if (cell == at || Actor.findChar(cell) != null) continue;
			if (best < 0 || PathFinder.distance[cell] < PathFinder.distance[best]) best = cell;
		}
		return best < 0 ? at : best;
	}

	public int depth() { return depth; }
	public int branch() { return branch; }
	public Level level() { return level; }
	public FloorNews news() { return news; }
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