package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.watabou.utils.Callback;

/**
 * Keeps shots true. The game decides what a bolt, an arrow or a thrown weapon hits as it lands, by
 * looking at the cell it was aimed at. In the original nothing moves while it flies. Here an enemy
 * could walk off in that moment, and a shot that passed right through it would miss. So time holds
 * its breath while the hero's own shot is in the air, a few tenths of a second at most.
 */
public final class Shots {
	/** Seconds after which a shot that never lands, its screen gone for example, is forgotten. */
	static final float LOST = 2;
	/** Seconds for which a click on the cell an enemy just left still means that enemy. */
	static final float FOLLOW = 0.3f;

	private static int flying;
	private static float held;

	private Shots() {}

	/** Called as anything takes off that has something to do when it lands. Returns what to call then instead. */
	public static Callback launched(Callback landed) {
		if (landed == null || !RealTime.active()) return landed;
		flying++;
		held = 0;
		return new Callback() {
			private boolean done;

			@Override
			public void call() {
				if (!done && flying > 0) flying--;
				done = true;
				landed.call();
			}
		};
	}

	static void clear() {
		flying = 0;
		held = 0;
	}

	/** Whether this step must wait. Enemies' shots hold nobody up: only a hero who waits for their own does. */
	static boolean hold(Hero h) {
		if (flying == 0 || h == null || h.ready || !((RtActor) h).spdcoop$parked()) return false;
		held += RealTime.DT;
		if (held > LOST) {
			clear();
			return false;
		}
		return true;
	}

	/** The cell a click is really about: that of an enemy who stepped off the clicked one a moment ago. */
	public static int follow(int cell) {
		if (!RealTime.active() || Dungeon.level == null || cell < 0 || Actor.findChar(cell) != null) return cell;
		for (Mob m : Dungeon.level.mobs) {
			RtMob r = (RtMob) m;
			if (r.spdcoop$steppedFrom() == cell && RealTime.real() - r.spdcoop$steppedAt() <= FOLLOW
					&& m.isAlive() && m.invisible <= 0 && Dungeon.level.heroFOV[m.pos]) return m.pos;
		}
		return cell;
	}
}
