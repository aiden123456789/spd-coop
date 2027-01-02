package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.watabou.noosa.Game;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Supplier;
import spdcoop.api.WhenAllFall;
import spdcoop.api.Balance;
import spdcoop.api.StepAim;
import spdcoop.api.Trinities;
import spdcoop.realtime.logic.Beat;
import spdcoop.realtime.logic.FixedStep;
import spdcoop.realtime.logic.TurnMeter;
import spdcoop.realtime.mixin.ActorStatics;

/**
 * Replaces the original's turn loop with a clock that advances 40 times a second.
 *
 * <p>Every creature keeps the original's "next action" time, and one original turn is one
 * second, or a little less in a fight (see {@link #turnSeconds}). A creature whose turn ended without calling {@code next()} is waiting for an
 * animation, exactly as in the original, and is skipped until it does.
 */
public final class RealTime {
	static { Trinities.parts = new TrinityParts(); }

	public static final float DT = 1 / 40f;
	/** Acts one creature may take in a single step before it is assumed to be stuck. */
	static final int LOOP_LIMIT = 200;
	/** Seconds a creature may wait for an animation before it is released. */
	static final float STUCK_AFTER = 3f;
	/** Seconds between the end of a step and the next that make it a pause. The quick pace has less. */
	private static final float STANDS_AFTER = 0.22f;

	/**
	 * One floor's time. The window has one; every server room has its own and makes it current
	 * with {@link RealTime#use} for as long as that room's floor is.
	 */
	public static final class Clock {
		private boolean active;
		/** Rule time: what creatures' turn times are compared with. Stops while time is frozen. */
		private float world;
		/** Seconds of play that have passed, frozen time included. */
		private float real;
		private float turnSeconds = 1;
		private float lastNow = Float.NaN;
		private int turns;
		private int loopTrips;
		/** For whom time stands still while the rest of the floor goes on. */
		private Set<Char> held = Set.of();
		/** What was dealt since somebody last looked. */
		private final List<Hits.Hit> hits = new ArrayList<>();
		/** What was done since then. */
		private final List<Acts.Act> acts = new ArrayList<>();
		private final Set<String> abandoned = new TreeSet<>();
		private final Supplier<List<Hero>> heroes;
		private final Function<Actor, Hero> heroFor;

		private Clock(Supplier<List<Hero>> heroes, Function<Actor, Hero> heroFor) {
			this.heroes = heroes;
			this.heroFor = heroFor;
		}

		/**
		 * A running clock for a room with several heroes. Rule code reads {@code Dungeon.hero} to
		 * find out whose turn it is, so {@code heroFor} names the hero each actor's turn is about.
		 */
		public static Clock room(Supplier<List<Hero>> heroes, Function<Actor, Hero> heroFor) {
			Clock c = new Clock(heroes, heroFor);
			c.active = true;
			return c;
		}

		public float world() { return world; }
		/** Turns run so far. */
		public int turns() { return turns; }
		/** How often a creature had to be stopped for acting too often. */
		public int loopTrips() { return loopTrips; }

		/** The kinds of creature that waited for an animation nobody finished. */
		public Set<String> abandoned() { return abandoned; }

		private void hero(Hero h) {
			if (heroFor != null) Dungeon.hero = heroFor.apply(h);
		}
	}

	private static final Clock SOLO = new Clock(() -> Dungeon.hero == null ? List.of() : List.of(Dungeon.hero), null);
	private static Clock clock = SOLO;
	private static Actor acting;
	private static final FixedStep STEPS = new FixedStep(DT, 5);

	/**
	 * Set while the window shows a floor another computer runs. It is called every frame in place
	 * of the clock, and no creature here takes a turn.
	 */
	public static Runnable replica;
	/** Whether the host says that this window's hero is in a fight. Only it knows whom enemies are after. */
	public static boolean replicaFighting;
	/** The turn of the enemy this window's hero faces, as the host last told. Never begun if there is none. */
	public static final TurnMeter replicaFoe = new TurnMeter();
	/** Turns that go by in a second on that floor, as the host last told. */
	public static float replicaPace = 1;
	/** Seconds this window has shown that floor for. The clock itself stands still here. */
	public static float replicaTime;

	private RealTime() {}

	/** Whether the player's own hero is in a fight, wherever the rules run. */
	public static boolean showsFight() {
		if (replica != null) return replicaFighting;
		return active() && Dungeon.hero != null && Dungeon.hero.isAlive() && Pace.fighting(Dungeon.hero);
	}

	/** The time that {@link RtHero#spdcoop$turn} is measured in, wherever the rules run. */
	public static float shownTime() { return replica != null ? replicaTime : real(); }

	/** How far along the player's own turn is in a fight, from 0 to 1. The beat goes on while they stand still. */
	public static float heroBeat() {
		TurnMeter turn = ((RtHero) Dungeon.hero).spdcoop$turn();
		float now = shownTime();
		if (now < turn.until()) return turn.progress(now);
		if (replica == null) return Beat.phase(world());
		// The host has the beat, but the enemy's turns are on it.
		return (replicaFoe.until() > 0 ? replicaFoe : turn).beat(now, Balance.get().combatTurn());
	}

	/** Whether this creature has done its step and now waits for a while, rather than running on. */
	public static boolean standsStill(Char c) {
		if (replica != null) return replicaFighting;
		return active() && (((RtActor) c).spdcoop$rtTime() - world()) * turnSeconds() > STANDS_AFTER;
	}

	/** Makes {@code c} the current clock and returns the one it replaces, to put back afterwards. */
	public static Clock use(Clock c) {
		Clock before = clock;
		clock = c;
		return before;
	}

	public static boolean active() { return clock.active; }

	static void hit(Hits.Hit h) {
		if (clock.hits.size() >= 200) clock.hits.clear(); // nobody looks
		clock.hits.add(h);
	}

	/** What was dealt on this clock since the last time. */
	public static List<Hits.Hit> takeHits() {
		List<Hits.Hit> out = List.copyOf(clock.hits);
		clock.hits.clear();
		return out;
	}

	static void act(Acts.Act a) {
		if (clock.acts.size() >= 200) clock.acts.clear(); // nobody looks
		clock.acts.add(a);
	}

	/** What was done on this clock since the last time. */
	public static List<Acts.Act> takeActs() {
		List<Acts.Act> out = List.copyOf(clock.acts);
		clock.acts.clear();
		return out;
	}

	/** Whether the current clock belongs to a room, where other heroes play on when one dies. */
	public static boolean inRoom() { return clock.heroFor != null; }
	public static float world() { return clock.world; }
	public static float real() { return clock.real; }
	/** The heroes the current clock serves: the player's own, or everyone in the room. */
	public static List<Hero> heroes() { return clock.heroes.get(); }
	/**
	 * Real seconds one turn lasts right now. In a fight every turn is shorter, for steps, attacks, spells
	 * and effects alike, so they all keep the original's proportions. In a room one hero's fight sets the
	 * pace for everyone on the floor, since they share its clock.
	 */
	public static float turnSeconds() { return clock.turnSeconds; }
	/** How many turns go by in a second right now for the current hero: none while time is stopped for them. */
	public static float turnsPerSecond() { return frozen() || held(Dungeon.hero) || spares(Dungeon.hero) ? 0 : 1 / turnSeconds(); }
	/** The creature whose turn is running, or null. */
	public static Actor acting() { return acting; }
	/** How often a creature had to be stopped for acting too often. Tests expect zero. */
	public static int loopTrips() { return clock.loopTrips; }
	/** The kinds of creature that waited for an animation nobody finished, and lost what it would have done. Tests expect none. */
	public static Set<String> abandoned() { return clock.abandoned; }

	/** Called when a floor is shown. Turns the clock on; only tests leave it off. */
	public static void start(boolean on) {
		clock.active = on;
		if (!inRoom()) {
			Shots.clear();
			NextInput.clear();
			StepAim.forget();
		}
		clock.hits.clear();
		clock.acts.clear();
		float before = clock.lastNow, realBefore = clock.real;
		clock.world = Actor.now();
		clock.real = clock.world;
		clock.lastNow = clock.world;
		resetClocks(clock.heroes.get(), clock.world - before);
		// Whoever waits for an animation of the floor's last showing does not wait any longer for it.
		for (Actor a : ActorStatics.spdcoop$rtAll()) ((RtActor) a).spdcoop$parkedAt(((RtActor) a).spdcoop$parkedAt() + clock.real - realBefore);
	}

	/**
	 * The floor's clock was set forward by this, or back: the game sets it to about zero whenever it saves, also in the
	 * middle of a fight. It moves the creatures' own times with it, but knows nothing of the ones kept here. An enemy
	 * whose next attack stayed at the old time would stand still until the clock is there again.
	 */
	private static void resetClocks(List<Hero> all, float by) {
		if (Float.isNaN(by)) by = 0; // a floor that has not run yet: nothing here counts from an earlier time. Without this no enemy who was there from the start would ever strike
		for (Hero h : all) ((RtHero) h).spdcoop$resetClocks();
		for (Actor a : ActorStatics.spdcoop$rtAll()) {
			if (!(a instanceof RtMob m)) continue;
			m.spdcoop$turn().clear();
			m.spdcoop$gate().move(by);
			m.spdcoop$lastTurn(m.spdcoop$lastTurn() + by); // NaN stays what it is
		}
	}

	/** Called every frame with the seconds since the last one. */
	public static void frame(float elapsed) {
		if (!clock.active) return;
		int steps = STEPS.advance(elapsed);
		for (int i = 0; i < steps; i++) tick();
	}

	public static void tick() {
		Clock c = clock;
		List<Hero> all = c.heroes.get();
		if (all.stream().noneMatch(Hero::isAlive)) {
			if (!all.isEmpty() && Dungeon.level != null)
				for (Mob m : new ArrayList<>(Dungeon.level.mobs)) if (m instanceof WhenAllFall w) w.allFell();
			return;
		}
		// Not even the clocks that go on in frozen time: the player is only looking for a place.
		c.held = Set.of();
		if (!shared() && all.stream().anyMatch(StepAim::still)) return;
		// In a room nothing really flies: a server has no screen, and shots land at once.
		if (!inRoom() && Shots.hold(Dungeon.hero)) return;
		// The game moves "now" itself when a floor loads; follow it.
		if (Actor.now() != c.lastNow) {
			c.world = Actor.now();
			resetClocks(all, c.world - c.lastNow);
		}
		c.real += DT;
		boolean frozen = frozen();
		List<Hero> living = all.stream().filter(Hero::isAlive).toList();
		for (Hero h : living) LethalHaste.tick(h);
		c.held = Held.find(living);
		List<Hero> waiting = living.stream().filter(Pace::waits).toList();
		boolean allWait = waiting.size() == living.size();
		c.turnSeconds = allWait ? Pace.WAITING : (float) living.stream().mapToDouble(Pace::turnSeconds).min().orElse(1);
		int part = (int) (c.world / Pace.WAITING);
		float by = frozen ? 0 : DT / c.turnSeconds;
		c.world += by;
		if (!c.held.isEmpty()) for (Actor a : new ArrayList<>(ActorStatics.spdcoop$rtAll())) if (Held.holds(c.held, a)) Held.skip(a, by, DT);
		if (!allWait && (int) (c.world / Pace.WAITING) > part) for (Hero h : waiting) if (!held(h)) Pace.hurry(h);

		for (Hero h : all) {
			if (held(h)) continue;
			c.hero(h);
			if (h.isAlive()) TimeStop.pass(h, DT, living.size() > 1);
			Combat.beforeStep(h, c.world, c.real);
			Readied.step(h);
		}
		runActors(frozen, all);

		ActorStatics.spdcoop$rtNow(c.world);
		ActorStatics.spdcoop$rtCurrent(null);
		acting = null;
		c.lastNow = Actor.now();
	}

	private static void runActors(boolean frozen, List<Hero> all) {
		Map<Actor, Integer> turns = new IdentityHashMap<>();
		for (int guard = 0; guard < 20_000; guard++) {
			if (Game.instance != null && Game.switchingScene()) return;
			Actor next = earliest(frozen);
			if (next == null) return;
			clock.turns++;
			if (clock.heroFor != null) Dungeon.hero = clock.heroFor.apply(next);
			try {
				run(next);
			} catch (RuntimeException e) {
				if (!inRoom()) throw e;
				skip(next, e);
			}
			if (turns.merge(next, 1, Integer::sum) > LOOP_LIMIT) {
				// A rule that never spends time would hang the game. Make it wait instead.
				((RtActor) next).spdcoop$rtTime(clock.world + 1);
				clock.loopTrips++;
				Game.reportException(new IllegalStateException(next.getClass().getName() + " acted " + LOOP_LIMIT + " times without time passing"));
			}
			if (all.stream().noneMatch(Hero::isAlive)) return;
		}
	}

	/** Turns that a host could not finish, since it started. Tests expect none. */
	public static int broken() { return broken; }
	private static int broken;
	/** Something that fails at every turn need not fill the log. */
	private static final int LOGGED = 20;

	/** A rule broke over this one's turn. It loses the turn, and nobody else does: that is no reason to end everybody's game. */
	private static void skip(Actor a, RuntimeException e) {
		((RtActor) a).spdcoop$rtTime(clock.world + 1);
		((RtActor) a).spdcoop$parked(false);
		acting = null;
		if (broken++ >= LOGGED) return;
		System.err.println(a.getClass().getName() + " lost a turn:");
		e.printStackTrace();
	}

	private static Actor earliest(boolean frozen) {
		float world = clock.world, real = clock.real;
		Actor next = null;
		float best = Float.MAX_VALUE;
		for (Actor a : new ArrayList<>(ActorStatics.spdcoop$rtAll())) {
			RtActor r = (RtActor) a;
			if (Held.holds(clock.held, a)) continue;
			if (r.spdcoop$parked()) {
				boolean idleHero = a instanceof Hero h && h.ready;
				if (idleHero || real - r.spdcoop$parkedAt() < STUCK_AFTER) continue;
				clock.abandoned.add(a.getClass().getSimpleName());
				r.spdcoop$parked(false); // an animation never reported back; carry on without it
			}
			float t = r.spdcoop$rtTime();
			if (t > world) continue;
			// While time is frozen only heroes and visual effects move.
			if (frozen && !(a instanceof Hero) && a.actPriority() < 100) continue;
			if (a instanceof Hero h && real < ((RtHero) h).spdcoop$bodyUntil()) continue;
			if (t < best || t == best && (next == null || a.actPriority() > next.actPriority())) {
				best = t;
				next = a;
			}
		}
		return next;
	}

	private static void run(Actor a) {
		RtActor r = (RtActor) a;
		ActorStatics.spdcoop$rtNow(r.spdcoop$rtTime());
		ActorStatics.spdcoop$rtCurrent(a);
		acting = a;
		r.spdcoop$nextCalled(false);
		float before = r.spdcoop$rtTime();
		if (a instanceof RtMob m) m.spdcoop$turnBegins();
		boolean keepGoing = a instanceof Mob m ? TurnCounters.act(m, r.spdcoop$rtTime(), r::spdcoop$rtAct) : r.spdcoop$rtAct();
		if (a instanceof Mob m) {
			Beats.ended(m, before);
			turnOf(m);
		}
		if (!keepGoing && !r.spdcoop$nextCalled()) {
			r.spdcoop$parked(true);
			r.spdcoop$parkedAt(clock.real);
		}
		acting = null;
	}

	/** Notes how long this enemy's turn lasts now. Waiting for the next attack is one turn, however often it looks around. */
	private static void turnOf(Mob m) {
		RtMob r = (RtMob) m;
		float now = clock.world;
		boolean waits = r.spdcoop$gate().engaged() && !r.spdcoop$gate().ready(now);
		r.spdcoop$turn().begin(now, (waits ? r.spdcoop$gate().readyAt() : ((RtActor) m).spdcoop$rtTime()) - now);
	}

	/** Whether one of the heroes here has stopped time for the whole floor. */
	public static boolean frozen() {
		boolean all = !shared();
		return heroes().stream().anyMatch(h -> freezesTime(h) || all && StepAim.still(h));
	}

	/** Whether friends are on this floor, who only wait for a hero that picks a place if {@link Held} says so. */
	private static boolean shared() { return inRoom() && heroes().stream().filter(Hero::isAlive).count() > 1; }

	/** Whether time stands still for this hero, and not for the whole floor. */
	public static boolean held(Hero h) { return h != null && Held.waits(clock.held, h); }

	/** Whether others wait while this hero walks, see {@link LethalHaste}. Nothing happens to them meanwhile. */
	public static boolean spares(Hero h) { return h != null && clock.held.contains(h) && !held(h); }

	public static boolean freezesTime(Hero h) {
		return h.buff(TimekeepersHourglass.timeFreeze.class) != null || h.buff(Swiftthistle.TimeBubble.class) != null;
	}
}
