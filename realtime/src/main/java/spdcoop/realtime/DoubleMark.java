package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;

/**
 * The rogue's talent Double Mark. In the original the second mark is cheaper if no time passes in between, and here that
 * was over before anybody could aim. So the second one goes by itself to the nearest enemy that has none.
 */
public final class DoubleMark {
	private DoubleMark() {}

	public static final String WORDS = "Death Mark also marks the closest enemy in sight that is not marked yet, if there is enough charge left. That second mark costs less than the first:"
			+ "\n\n_+1:_ _30% less_\n\n_+2:_ _50% less_\n\n_+3:_ _65% less_\n\n_+4:_ _75% less_";

	/** The nearest enemy the hero sees that is not marked, or null. */
	public static Mob next(Hero h) {
		Mob near = null;
		for (Mob m : Dungeon.level.mobs) {
			if (m.alignment != Char.Alignment.ENEMY || !m.isAlive() || m.invisible > 0 || !Dungeon.level.heroFOV[m.pos] || m.buff(DeathMark.DeathMarkTracker.class) != null) continue;
			if (near == null || Dungeon.level.trueDistance(m.pos, h.pos) < Dungeon.level.trueDistance(near.pos, h.pos)) near = m;
		}
		return near;
	}
}
