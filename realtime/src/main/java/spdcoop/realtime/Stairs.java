package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Stepping on the stairs takes the hero down or up at once. The original asks for a second click while
 * an enemy is in sight, which in real time leaves the hero standing on the stairs in the middle of a
 * fight. That is only for who was sent there: whoever has another place to go walks around the stairs, or over
 * them if there is no other way. Only a step onto them counts: some are several cells wide, and whoever arrives on those can walk
 * about on them. The way out of the dungeon still takes a click.
 */
public final class Stairs {
	/** What taking the stairs does. Checks without a window put their own here. */
	public static BiPredicate<Hero, LevelTransition> take = (h, stairs) -> Dungeon.level.activateTransition(h, stairs);

	/** Whether this hero stepped there for something else: to help up a friend who fell on the stairs. */
	public static Predicate<Hero> stays = h -> false;

	private Stairs() {}

	/** Where a hero may walk who is going to {@code target}: not over stairs on the way there. */
	public static boolean[] around(Hero h, int target, boolean[] passable) {
		boolean[] out = passable.clone();
		for (LevelTransition t : Dungeon.level.transitions) {
			if (t.inside(target) || t.inside(h.pos)) continue;
			for (int y = Math.max(0, t.top); y <= t.bottom; y++) for (int x = Math.max(0, t.left); x <= t.right; x++) {
				int cell = x + y * Dungeon.level.width();
				if (cell < out.length) out[cell] = false;
			}
		}
		return out;
	}

	/** The hero just took a step from this cell, on the way to {@code target}. */
	public static void stepped(Hero h, int from, int target) {
		if (!RealTime.active() || h != Dungeon.hero || !h.isAlive()) return;
		LevelTransition stairs = Dungeon.level.getTransition(h.pos);
		if (stairs == null || stairs.inside(from) || !stairs.inside(target)) return;
		// With the Amulet the way is up, and down takes a click.
		if (stairs.type != LevelTransition.Type.REGULAR_ENTRANCE && (stairs.type != LevelTransition.Type.REGULAR_EXIT || Statistics.amuletObtained)) return;
		if (Dungeon.level.locked || Dungeon.level.plants.containsKey(h.pos) || stays.test(h)) return;
		take.test(h, stairs);
		h.curAction = null; // also when it only asked something: getting there would ask again
	}
}
