package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import java.util.function.BiPredicate;

/**
 * Stepping on the stairs down takes the hero down at once. The original asks for a second click while
 * an enemy is in sight, which in real time leaves the hero standing on the stairs in the middle of a
 * fight. The stairs up still work as they did, so nobody runs back up by accident.
 */
public final class Stairs {
	/** What taking the stairs does. Checks without a window put their own here. */
	public static BiPredicate<Hero, LevelTransition> take = (h, stairs) -> Dungeon.level.activateTransition(h, stairs);

	private Stairs() {}

	/** The hero just took a step. */
	public static void stepped(Hero h) {
		// A network game has one floor for now. With the Amulet the way is up.
		if (!RealTime.active() || RealTime.inRoom() || h != Dungeon.hero || !h.isAlive() || Statistics.amuletObtained) return;
		LevelTransition stairs = Dungeon.level.getTransition(h.pos);
		if (stairs == null || stairs.type != LevelTransition.Type.REGULAR_EXIT) return;
		if (Dungeon.level.locked || Dungeon.level.plants.containsKey(h.pos)) return;
		if (take.test(h, stairs)) h.curAction = null;
	}
}
