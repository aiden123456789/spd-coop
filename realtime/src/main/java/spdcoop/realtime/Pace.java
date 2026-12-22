package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import spdcoop.api.Balance;

/**
 * How long a step takes. Normally everyone walks at the quick real-time pace. In a fight a step takes
 * a turn, like an attack, so it goes turn by turn and leaves time to think. The clock itself runs a
 * little quicker then: see {@link RealTime#turnSeconds}. A game can be started without this pace; then
 * nothing ever counts as a fight here.
 */
public final class Pace {
	private Pace() {}

	/** Turns one of the hero's steps takes at normal speed. */
	public static float heroStep(Hero h) {
		return fighting(h) ? Balance.get().heroAttack() : Balance.get().heroStep();
	}

	/**
	 * Turns one of this creature's steps takes at normal speed. Whatever a fighting hero can see, and
	 * whatever is after them, keeps to turns. Easy gives enemies a third of the turns, steps included.
	 */
	public static float mobStep(Mob m) {
		for (Hero h : RealTime.heroes()) {
			if (!h.isAlive() || !sees(h, m) && !after(m, h) || !fighting(h)) continue;
			return m.alignment == Char.Alignment.ENEMY ? Balance.get().enemyAttack(Settings.difficulty()) : Balance.get().heroAttack();
		}
		return Balance.get().enemyStep();
	}

	/** Whether an enemy is in this hero's line of sight, or after them from anywhere. Either one is enough. */
	public static boolean fighting(Hero h) {
		if (Dungeon.level == null || !Settings.slowCombat()) return false;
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
