package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.watabou.noosa.Game;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import spdcoop.api.Balance;
import spdcoop.realtime.logic.FixedStep;
import spdcoop.realtime.mixin.ActorStatics;

/**
 * Replaces the original's turn loop with a clock that advances 40 times a second.
 *
 * <p>Every creature keeps the original's "next action" time, and one original turn is one
 * second, or a little less in a fight (see {@link #turnSeconds}). A creature whose turn ended without calling {@code next()} is waiting for an
 * animation, exactly as in the original, and is skipped until it does.
 */
public final class RealTime {
	public static final float DT = 1 / 40f;
	/** Acts one creature may take in a single step before it is assumed to be stuck. */
	static final int LOOP_LIMIT = 200;
	/** Seconds a creature may wait for an animation before it is released. */
	static final float STUCK_AFTER = 3f;

	private static boolean active;
	/** Rule time: what creatures' turn times are compared with. Stops while time is frozen. */
	private static float world;
	/** Seconds of play that have passed, frozen time included. */
	private static float real;
	private static float turnSeconds = 1;
	private static float lastNow = Float.NaN;
	private static Actor acting;
	private static int loopTrips;
	private static final FixedStep STEPS = new FixedStep(DT, 5);

	/** Heroes the clock serves. Solo play has one; a server room supplies its own list. */
	public static Supplier<List<Hero>> heroes = () -> Dungeon.hero == null ? List.of() : List.of(Dungeon.hero);

	private RealTime() {}

	public static boolean active() { return active; }
	public static float world() { return world; }
	public static float real() { return real; }
	/**
	 * Real seconds one turn lasts right now. In a fight every turn is shorter, for steps, attacks, spells
	 * and effects alike, so they all keep the original's proportions.
	 */
	public static float turnSeconds() { return turnSeconds; }
	/** The creature whose turn is running, or null. */
	public static Actor acting() { return acting; }
	/** How often a creature had to be stopped for acting too often. Tests expect zero. */
	public static int loopTrips() { return loopTrips; }

	/** Called when a floor is shown. Turns the clock on if the player wants real time. */
	public static void start(boolean on) {
		active = on;
		world = Actor.now();
		real = world;
		lastNow = world;
		for (Hero h : heroes.get()) ((RtHero) h).spdcoop$resetClocks();
	}

	/** Called every frame with the seconds since the last one. */
	public static void frame(float elapsed) {
		if (!active) return;
		int steps = STEPS.advance(elapsed);
		for (int i = 0; i < steps; i++) tick();
	}

	public static void tick() {
		List<Hero> all = heroes.get();
		if (all.stream().noneMatch(Hero::isAlive)) return;
		// The game moves "now" itself when a floor loads; follow it.
		if (Actor.now() != lastNow) {
			world = Actor.now();
			for (Hero h : all) ((RtHero) h).spdcoop$resetClocks();
		}
		real += DT;
		boolean frozen = all.stream().anyMatch(RealTime::freezesTime);
		turnSeconds = all.stream().anyMatch(h -> h.isAlive() && Pace.fighting(h)) ? Balance.get().combatTurn() : 1;
		if (!frozen) world += DT / turnSeconds;

		for (Hero h : all) Combat.beforeStep(h, world, real);
		runActors(frozen, all);

		ActorStatics.spdcoop$rtNow(world);
		ActorStatics.spdcoop$rtCurrent(null);
		acting = null;
		lastNow = Actor.now();
	}

	private static void runActors(boolean frozen, List<Hero> all) {
		Map<Actor, Integer> turns = new IdentityHashMap<>();
		for (int guard = 0; guard < 20_000; guard++) {
			if (Game.instance != null && Game.switchingScene()) return;
			Actor next = earliest(frozen);
			if (next == null) return;
			run(next);
			if (turns.merge(next, 1, Integer::sum) > LOOP_LIMIT) {
				// A rule that never spends time would hang the game. Make it wait instead.
				((RtActor) next).spdcoop$rtTime(world + 1);
				loopTrips++;
				Game.reportException(new IllegalStateException(next.getClass().getName() + " acted " + LOOP_LIMIT + " times without time passing"));
			}
			if (all.stream().noneMatch(Hero::isAlive)) return;
		}
	}

	private static Actor earliest(boolean frozen) {
		Actor next = null;
		float best = Float.MAX_VALUE;
		for (Actor a : new ArrayList<>(ActorStatics.spdcoop$rtAll())) {
			RtActor r = (RtActor) a;
			if (r.spdcoop$parked()) {
				boolean idleHero = a instanceof Hero h && h.ready;
				if (idleHero || real - r.spdcoop$parkedAt() < STUCK_AFTER) continue;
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
		boolean keepGoing = a instanceof Mob m ? TurnCounters.act(m, r.spdcoop$rtTime(), r::spdcoop$rtAct) : r.spdcoop$rtAct();
		if (!keepGoing && !r.spdcoop$nextCalled()) {
			r.spdcoop$parked(true);
			r.spdcoop$parkedAt(real);
		}
		acting = null;
	}

	public static boolean freezesTime(Hero h) {
		return h.buff(TimekeepersHourglass.timeFreeze.class) != null || h.buff(Swiftthistle.TimeBubble.class) != null;
	}
}
