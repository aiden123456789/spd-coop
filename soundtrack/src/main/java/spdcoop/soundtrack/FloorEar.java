package spdcoop.soundtrack;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * Hears doors, tall grass and plants by what became of them in sight of the hero. That is the same for
 * whoever did it, and in a network game, where a window is only told how the floor looks now.
 */
final class FloorEar {
	enum Event { OPENED, SHUT, RUSTLED }

	/** More than this at once is the floor being rebuilt, as Tengu's is, and not somebody walking. */
	private static final int REBUILT = 40;

	static final int DOOR = Terrain.DOOR, OPEN_DOOR = Terrain.OPEN_DOOR, TALL = Terrain.HIGH_GRASS, SHORT = Terrain.GRASS,
			FURROWED = Terrain.FURROWED_GRASS, EMBERS = Terrain.EMBERS;

	private Object floor;
	private int[] map;
	private boolean[] plants;

	/**
	 * @param floor   the floor itself, or null for none; another object means another visit
	 * @param plant   whether something grows in a cell
	 * @param seen    what the hero sees
	 * @param someone whether anybody is in that cell or beside it: fire takes grass and plants too
	 */
	Set<Event> listen(Object floor, int[] map, IntPredicate plant, boolean[] seen, IntPredicate someone) {
		Set<Event> out = EnumSet.noneOf(Event.class);
		if (floor == null) {
			this.floor = null;
			return out;
		}
		boolean fresh = floor != this.floor || this.map.length != map.length;
		if (fresh) {
			this.floor = floor;
			this.map = map.clone();
			plants = new boolean[map.length];
		}
		int changed = 0;
		for (int i = 0; i < map.length; i++) {
			int was = this.map[i], is = map[i];
			boolean grew = plants[i], grows = plant.test(i);
			if (was == is && grew == grows) continue;
			this.map[i] = is;
			plants[i] = grows;
			changed++;
			if (fresh || i >= seen.length || !seen[i]) continue;
			if (was == DOOR && is == OPEN_DOOR) out.add(Event.OPENED);
			else if (was == OPEN_DOOR && is == DOOR) out.add(Event.SHUT);
			boolean trampled = was == TALL && (is == SHORT || is == FURROWED);
			boolean stirred = grew && !grows && is != EMBERS;
			if ((trampled || stirred) && someone.test(i)) out.add(Event.RUSTLED);
		}
		if (changed > REBUILT) out.clear();
		return out;
	}
}
