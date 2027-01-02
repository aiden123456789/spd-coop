package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import spdcoop.realtime.logic.Beat;

/**
 * Keeps the hero and the enemies on one {@link Beat} in a fight, so that their turns begin and end
 * together. Whoever does something at an odd moment is back on the beat when it ends. A click or key
 * between two beats waits for the next. Items act at once, and their turn ends on a beat.
 */
public final class Beats {
	private Beats() {}

	/** Whether this hero goes by the beat now. */
	public static boolean keeps(Hero h) {
		return RealTime.active() && Pace.fighting(h) && !RealTime.frozen() && !RealTime.spares(h);
	}

	/** Whether this creature does. */
	static boolean keeps(Mob m) {
		return RealTime.active() && Pace.byTurns(m) && !RealTime.frozen();
	}

	/** An idle hero's next action starts now, or in a fight on the next beat if this one has passed. */
	static void idle(Hero h) {
		RtHero x = (RtHero) h;
		RtActor r = (RtActor) h;
		float world = RealTime.world();
		if (mayAct(h)) {
			if (r.spdcoop$rtTime() < world || waits(h)) r.spdcoop$rtTime(world);
		} else if (r.spdcoop$rtTime() < Beat.next(world)) {
			x.spdcoop$waitsFor(Beat.next(world));
			r.spdcoop$rtTime(Beat.next(world));
		}
	}

	/** Whether the beat lets this hero start something now. */
	static boolean mayAct(Hero h) {
		RtHero x = (RtHero) h;
		return !keeps(h) || Beat.open(RealTime.world(), Math.max(x.spdcoop$freeAt(), x.spdcoop$weapon().readyAt()));
	}

	/** Whether the hero has nothing to do but wait for the next beat. */
	public static boolean waits(Hero h) {
		float t = ((RtActor) h).spdcoop$rtTime();
		return t == ((RtHero) h).spdcoop$waitsFor() && t > RealTime.world();
	}

	/** The hero just spent this many turns; {@code before} is when they could have acted. */
	public static void spent(Hero h, float before, float turns) {
		RtHero x = (RtHero) h;
		RtActor r = (RtActor) h;
		float world = RealTime.world(), real = RealTime.real(), turn = RealTime.turnSeconds();
		// An item can be used while waiting for a beat. Its time starts now, not then.
		boolean early = before == x.spdcoop$waitsFor() && before > world;
		if (!keeps(h)) {
			if (early && !RealTime.frozen()) r.spdcoop$rtTime(world + turns);
			x.spdcoop$busyUntil(real + turns * turn);
			x.spdcoop$turn().begin(real, turns * turn);
			return;
		}
		float end = x.spdcoop$beat().end(early ? world : before, turns);
		r.spdcoop$rtTime(end);
		x.spdcoop$freeAt(end);
		// The floor's clock decides. The body's own must not hold the hero back a moment past the beat.
		x.spdcoop$busyUntil(real + (end - world) * turn - 2 * RealTime.DT);
		show(x, end, turns);
	}

	/** The hero does nothing until then, and may go on right after. */
	public static void hold(Hero h, float until) {
		RtHero x = (RtHero) h;
		((RtActor) h).spdcoop$rtTime(until);
		x.spdcoop$freeAt(until);
		x.spdcoop$busyUntil(RealTime.real() + (until - RealTime.world()) * RealTime.turnSeconds() - 2 * RealTime.DT);
	}

	/** The hero just swung: the next swing or step comes when this one is over. */
	public static void swung(Hero h, float delay) {
		RtHero x = (RtHero) h;
		LethalHaste.acted(h);
		float world = RealTime.world(), swing = Combat.heroWeaponDelay(h, delay);
		if (keeps(h)) {
			float end = x.spdcoop$beat().end(world, swing);
			x.spdcoop$weapon().attacked(world, end - world);
			show(x, end, swing);
		} else {
			x.spdcoop$weapon().attacked(world, swing);
			x.spdcoop$turn().begin(RealTime.real(), swing * RealTime.turnSeconds());
		}
	}

	/** Shows a turn of this length that ends on time, however late it began. */
	private static void show(RtHero x, float end, float turns) {
		float until = RealTime.real() + (end - RealTime.world()) * RealTime.turnSeconds();
		if (until > x.spdcoop$turn().until()) x.spdcoop$turn().set(until - turns * RealTime.turnSeconds(), until);
	}

	/** This creature's turn is over and its next is set: put that on the beat. */
	static void ended(Mob m, float before) {
		RtActor r = (RtActor) m;
		RtMob x = (RtMob) m;
		float turns = r.spdcoop$rtTime() - before;
		if (turns <= 0 || !keeps(m)) return;
		// After an attack its next one is already set.
		boolean attacked = x.spdcoop$gate().engaged() && !x.spdcoop$gate().ready(RealTime.world());
		r.spdcoop$rtTime(attacked ? x.spdcoop$gate().readyAt() : x.spdcoop$beat().end(before, turns));
	}
}
