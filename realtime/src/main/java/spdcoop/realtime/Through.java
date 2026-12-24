package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE;

/**
 * What a hero throws, shoots or zaps goes past the other players. Everyone else still stops it, and so does
 * a player who is aimed at, as one can throw things to a friend. In single player there is nobody to pass.
 */
public final class Through {
	/** For {@link Ballistica}: the shooter ends up on the cell before the one that is hit, so nobody may stand there. */
	public static final int LANDS = 1 << 10;
	/** The cones of fire: the wand of fireblast and the potion of dragon's breath. */
	private static final int FIRE = Ballistica.STOP_TARGET | Ballistica.STOP_SOLID | Ballistica.IGNORE_SOFT_SOLID;

	private Through() {}

	/** Whether something on its way from one cell to another goes past this creature. */
	public static boolean passes(Char met, int from, int to) {
		if (!(met instanceof Hero) || met.pos == to || met.pos == from) return false;
		Char by = Actor.findChar(from);
		return by instanceof Hero || by instanceof WandOfWarding.Ward;
	}

	/** For a leap that would end where another player stands: it is blocked by the first one in the way, as in the original. */
	public static void land(Ballistica way) {
		if ((way.collisionProperties & LANDS) != 0 && way.dist > 1 && Actor.findChar(way.path.get(way.dist - 1)) != null) block(way);
	}

	/** Whoever is thrown back does not go past anyone. */
	public static void block(Ballistica way) {
		if ((way.collisionProperties & Ballistica.STOP_CHARS) == 0) return;
		for (int i = 1; i < way.dist; i++) {
			if (Actor.findChar(way.path.get(i)) == null) continue;
			way.dist = i;
			way.collisionPos = way.path.get(i);
			return;
		}
	}

	/** A hero's fire leaves out the cells of the other players. It may still spread to them over grass. */
	public static void spare(ConeAOE cone, int params) {
		int from = cone.coreRay.sourcePos;
		if (params != FIRE || !(Actor.findChar(from) instanceof Hero)) return;
		cone.cells.removeIf(cell -> cell != from && Actor.findChar(cell) instanceof Hero);
	}
}
