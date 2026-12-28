package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Stepping on the stairs down takes the hero down at once. The original asks for a second click while
 * an enemy is in sight, which in real time leaves the hero standing on the stairs in the middle of a
 * fight. The stairs up still work as they did, so nobody runs back up by accident.
 */
public final class Stairs {
	/** What taking the stairs does. Checks without a window put their own here. */
	public static BiPredicate<Hero, LevelTransition> take = (h, stairs) -> Dungeon.level.activateTransition(h, stairs);

	/** Whether this hero stepped there for something else: to help up a friend who fell on the stairs. */
	public static Predicate<Hero> stays = h -> false;

	private Stairs() {}

	/** The hero just took a step. */
	public static void stepped(Hero h) {
		// With the Amulet the way is up.
		if (!RealTime.active() || h != Dungeon.hero || !h.isAlive() || Statistics.amuletObtained) return;
		LevelTransition stairs = Dungeon.level.getTransition(h.pos);
		if (stairs == null || stairs.type != LevelTransition.Type.REGULAR_EXIT) return;
		if (Dungeon.level.locked || Dungeon.level.plants.containsKey(h.pos) || stays.test(h)) return;
		if (take.test(h, stairs)) h.curAction = null;
	}
}
