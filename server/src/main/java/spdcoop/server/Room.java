package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.watabou.utils.PathFinder;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * One floor of one run, running the real game rules with no window and on a clock of its own.
 * A room is stepped by {@link Server}, which swaps the room's globals in before the step and
 * takes them back afterwards - see {@code docs/05-room-runtime.md} for why.
 *
 * <p>The clock is the one the window runs on, 40 times a second, and the rule for draining it
 * is the one {@code spdcoop.testkit.HeadlessMain} and {@code spdcoop.realtime.RealTime} already
 * share: run whichever actor is due, break ties by {@link Actor#actPriority()}, and never let a
 * single actor take more than {@value #LOOP_LIMIT} turns of the same step.
 *
 * <p>{@code Dungeon.hero} is not one hero per room but one per <em>turn</em>. Rule code reads
 * the static to find out who is acting, so {@link #heroFor} points it at the actor whose turn
 * is running - the actor itself if it is a hero, the hero it is buffing, or the nearest one.
 */
public final class Room {

	/** Turns one actor may take in a single step before it is assumed to have lost its time. */
	static final int LOOP_LIMIT = 200;
	/** Turns one step may take in total, so a rule that never yields cannot hang the server. */
	static final int STEP_LIMIT = 20_000;
	/** How far an idle hero's turn is pushed out when it asks for nothing. */
	static final float IDLE = 0.025f;

	private final int depth;
	private final int branch;
	private final Level level;
	private final Hero hero;
	private final List<Hero> heroes;
	private final Globals globals;
	private final Stands.Sink sink;
	private final Map<Actor, Integer> turns = new IdentityHashMap<>();

	private float clock;
	private int actions;
	private int spins;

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
		Stands.dress(level, sink);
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
		this.hero = hero;
		this.sink = sink;
		heroes = new ArrayList<>(List.of(hero));
		// Claimed last, so that it captures the actors Actor.init() has just registered.
		globals = new Globals(depth, branch, level, hero);
	}

	/** A fresh hero of the given class, ready to be put on a floor. */
	public static Hero hero(HeroClass cls) {
		Hero before = Dungeon.hero;
		Hero h = new Hero();
		// initHero dresses whatever the game thinks is the hero, so it has to be this one.
		Dungeon.hero = h;
		h.live();
		cls.initHero(h);
		Dungeon.hero = before;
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
			// A hero's stand-in reads Dungeon.hero for its spritesheet, so it is this hero for a moment.
			Hero first = Dungeon.hero;
			Dungeon.hero = h;
			try {
				Stands.standIn(h, sink);
			} finally {
				Dungeon.hero = first;
			}
			return h;
		} finally {
			globals.harvest();
		}
	}

	/** Advances this room's clock by {@code dt} seconds and runs everything that comes due. */
	public void step(float dt) {
		clock += dt;
		globals.install();
		try {
			// A mob spawned or a gas created mid-fight arrives without a stand-in; see Stands.
			Stands.standIns(level, sink);
			drain();
		} finally {
			globals.harvest();
		}
	}

	/**
	 * Runs {@code what} with this room's floor current. Player input arrives between steps, and
	 * the rules it turns into - a move, an attack, a quest - read {@code Dungeon.level} and the
	 * actor queue, so they have to run inside the room rather than beside it.
	 */
	public void withGlobals(Runnable what) {
		globals.install();
		try {
			what.run();
		} finally {
			globals.harvest();
		}
	}

	private void drain() {
		turns.clear();
		for (int guard = 0; guard < STEP_LIMIT; guard++) {
			Actor next = null;
			float best = clock;
			for (Actor a : Globals.actors()) {
				float t = Globals.time(a);
				if (t < best || t == best && (next == null || a.actPriority() > next.actPriority())) {
					best = t;
					next = a;
				}
			}
			if (next == null) return;
			float before = Globals.time(next);
			acting(next);
			Globals.act(next);
			actions++;
			if (Globals.time(next) != before) continue;
			if (next instanceof Hero) {
				// It asked for nothing - waiting on a player, or between real-time swings.
				Globals.spendTo(next, clock + IDLE);
				continue;
			}
			if (turns.merge(next, 1, Integer::sum) > LOOP_LIMIT) {
				// It never spent its turn. Make it wait a second rather than spin the room.
				Globals.spendTo(next, clock + 1);
				spins++;
			}
		}
		throw new IllegalStateException("time stopped moving at " + clock);
	}

	/** Puts the game's clock, current actor and "the hero" on the actor whose turn is next. */
	private void acting(Actor a) {
		Globals.setNow(Globals.time(a));
		Globals.setCurrent(a);
		Dungeon.hero = heroFor(a);
	}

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

	/** A cell beside the first hero for a joining player, or the hero's own cell if there is none. */
	private int joinCell() {
		for (int o : PathFinder.NEIGHBOURS8) {
			int cell = hero.pos + o;
			if (cell >= 0 && cell < level.length() && level.passable[cell] && level.findMob(cell) == null) {
				return cell;
			}
		}
		return hero.pos;
	}

	public int depth() { return depth; }
	public int branch() { return branch; }
	public Level level() { return level; }
	public Hero hero() { return hero; }
	public List<Hero> heroes() { return List.copyOf(heroes); }
	public float clock() { return clock; }
	/** Turns run so far, across every step. */
	public int actions() { return actions; }
	/** Actors pushed out for never spending a turn. */
	public int spins() { return spins; }
}