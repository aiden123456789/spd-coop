package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GreaterHaste;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import java.util.Map;
import java.util.WeakHashMap;
import spdcoop.api.StepAim;

/**
 * A few steps for which time stands still, which a duelist gets for a kill with a weapon's ability. In the original these steps take no
 * time, and here that was a jump of several tiles in one moment. Now she walks them as fast as ever, and enemies in sight wait for her,
 * with the friends who see them, as while somebody picks a place to jump to ({@link Held}). She has as long as for that, and anything but
 * walking ends it. While no enemy is about nobody waits, and then a step does not count either.
 */
public final class LethalHaste {
	/** What the game keeps to itself. */
	public interface Steps {
		int spdcoop$left();
		void spdcoop$left(int left);
	}

	/** Since when she can use it, or NaN before the blow is over that gave it to her, and when she last stepped. */
	private static final class Run { float began = Float.NaN, stepped = Float.NaN; }
	private static final Map<GreaterHaste, Run> RUNS = new WeakHashMap<>();

	private LethalHaste() {}

	/** It was given to her, or given again. The turn of the blow itself takes one in the original. */
	public static void given(GreaterHaste haste) {
		RUNS.put(haste, new Run());
		((Steps) haste).spdcoop$left(((Steps) haste).spdcoop$left() - 1);
	}

	private static Run of(Hero h) {
		GreaterHaste b = h.buff(GreaterHaste.class);
		return b == null ? null : RUNS.computeIfAbsent(b, k -> new Run()); // from a save
	}

	/** Whether this hero can use it now. */
	static boolean on(Hero h) {
		if (!RealTime.active() || !h.isAlive()) return false;
		Run r = of(h);
		return r != null && !Float.isNaN(r.began);
	}

	/** Called on every beat of the clock, before anybody acts. */
	static void tick(Hero h) {
		Run r = of(h);
		if (r == null) return;
		float real = RealTime.real();
		boolean free = Beats.waits(h) || ((RtActor) h).spdcoop$rtTime() <= RealTime.world() && real >= ((RtHero) h).spdcoop$bodyUntil() && ((RtHero) h).spdcoop$weapon().ready(RealTime.world());
		if (!free) return; // also so that the last step ends before time goes on
		if (Float.isNaN(r.began)) r.began = real;
		else if (((Steps) h.buff(GreaterHaste.class)).spdcoop$left() <= 0 || real - r.began >= StepAim.SECONDS) h.buff(GreaterHaste.class).detach();
	}

	/** She has made a step. */
	public static void stepped(Hero h) {
		if (!on(h)) return;
		of(h).stepped = RealTime.real();
		if (!RealTime.spares(h)) return;
		Steps s = (Steps) h.buff(GreaterHaste.class);
		s.spdcoop$left(s.spdcoop$left() - 1);
	}

	/** She has done something else that takes time. What she picks up as she steps is part of the step. */
	public static void acted(Hero h) {
		if (on(h) && of(h).stepped != RealTime.real()) h.buff(GreaterHaste.class).detach();
	}
}
