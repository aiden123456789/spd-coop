package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;

/**
 * A way off a floor that a hero has just taken. Stairs, falls, beacons, scrolls and quests all end
 * in the same place in the original: they say where to in {@code InterlevelScene} and open it.
 *
 * @param stairs which stairs of the new floor to come out of, or null when it is {@code cell}
 * @param cell where to arrive: -1 is the entrance and -2 the exit
 * @param pit whether a fall ends in the pit room under a weak floor
 * @param alone whether allies stay behind
 */
record Trip(int depth, int branch, LevelTransition.Type stairs, int cell, boolean fall, boolean pit, boolean alone) {

	/** What the rules have just asked for on the current floor, or null when it leads to no other floor. */
	static Trip asked() {
		if (InterlevelScene.mode == null) return null;
		switch (InterlevelScene.mode) {
			case DESCEND: case ASCEND:
				LevelTransition t = InterlevelScene.curTransition;
				if (t == null) return null;
				// The original leaves allies out of the city's quest area.
				boolean alone = t.destBranch != Dungeon.branch && Dungeon.depth >= 16 && Dungeon.depth <= 20;
				return new Trip(t.destDepth, t.destBranch, t.destType, -1, false, false, alone);
			case FALL:
				return new Trip(Dungeon.depth + 1, Dungeon.branch, null, -1, true, InterlevelScene.fallIntoPit, false);
			case RETURN:
				return new Trip(InterlevelScene.returnDepth, InterlevelScene.returnBranch, null, InterlevelScene.returnPos, false, false, false);
			default:
				return null;
		}
	}

	/** The cell this trip ends on. Call it with the new floor and the travelling hero current. */
	int arrival(Level level) {
		int at = fall ? level.fallCell(pit) : cell;
		LevelTransition t = stairs != null ? level.getTransition(stairs)
				: at == -2 ? level.getTransition(LevelTransition.Type.REGULAR_EXIT) : null;
		if (t != null) at = t.cell();
		if (at < 0 || at >= level.length() || level.invalidHeroPos(at)) at = level.getTransition(null).cell();
		return at;
	}
}
