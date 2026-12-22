package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import spdcoop.api.Balance;

/**
 * How long a step takes. Normally everyone walks at the quick real-time pace. With an enemy in sight or
 * after the hero, Normal goes by turns: a step takes one, like an attack. With slow combat turns are long
 * enough to think; without it they are as short as one of the hero's quick steps, for swings and bites
 * too. {@link RealTime#turnSeconds} says how long. Easy never changes pace.
 */
public final class Pace {
	private Pace() {}

	/** Turns one of the hero's steps takes at normal speed. */
	public static float heroStep(Hero h) {
		return byTurns(h) ? Balance.get().heroAttack() : Balance.get().heroStep();
	}

	/**
	 * Turns one of this creature's steps takes at normal speed. Whatever a hero in a fight can see, and
	 * whatever is after them, keeps to turns. Without slow combat, Normal lets the others walk as fast as
	 * the hero as well. Otherwise they are slower.
	 */
	public static float mobStep(Mob m) {
		for (Hero h : RealTime.heroes()) {
			if (!h.isAlive() || !sees(h, m) && !after(m, h) || !byTurns(h)) continue;
			return Balance.get().heroAttack();
		}
		return Settings.stepForStep() ? Balance.get().heroStep() : Balance.get().enemyStep();
	}

	/** Seconds a turn lasts for this hero's sake. */
	static float turnSeconds(Hero h) {
		if (!byTurns(h)) return 1;
		return Settings.slowCombat() ? Balance.get().combatTurn() : Balance.get().heroStep();
	}

	/** Whether the hero is in a fight on Normal, where a step takes a turn. */
	public static boolean byTurns(Hero h) {
		return Dungeon.level != null && (Settings.slowCombat() || Settings.stepForStep()) && threatened(h);
	}

	/** Whether the hero is in a fight that everyone slows down for. This is what the screen shows. */
	public static boolean fighting(Hero h) {
		return Dungeon.level != null && Settings.slowCombat() && threatened(h);
	}

	/** Whether an enemy is in this hero's line of sight, or after them from anywhere. Either one is enough. */
	private static boolean threatened(Hero h) {
		for (Mob m : Dungeon.level.mobs) if (after(m, h) || threat(m) && sees(h, m)) return true;
		return false;
	}

	/** An enemy, asleep or not, but no statue or other thing that only stands there. */
	private static boolean threat(Mob m) {
		return m.isAlive() && m.alignment == Char.Alignment.ENEMY && m.state != m.PASSIVE;
	}

	private static boolean after(Mob m, Hero h) {
		return threat(m) && m.state == m.HUNTING && m.isTargeting(h);
	}

	/** Really sees: enemies felt through walls, by mind vision for example, are not in the line of sight. */
	private static boolean sees(Hero h, Mob m) {
		return h.fieldOfView != null && h.fieldOfView.length == Dungeon.level.length() && h.fieldOfView[m.pos]
				&& m.invisible <= 0 && !h.mindVisionEnemies.contains(m);
	}
}
