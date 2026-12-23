package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.PathFinder;

/** What a hero with a pickaxe can mine from where they stand. */
public final class Rock {
	/** Best first. Plain rock costs food, so that is only mined by walking into it. */
	private static final int[] WORTH = {Terrain.WALL_DECO, Terrain.MINE_CRYSTAL, Terrain.MINE_BOULDER};

	private Rock() {}

	/** The cell beside the hero to mine, or -1. What they stand on, such as an item or the way out, goes first. */
	public static int beside() {
		Hero h = Dungeon.hero;
		Level l = Dungeon.level;
		if (h == null || !(l instanceof MiningLevel) || h.belongings.getItem(Pickaxe.class) == null) return -1;
		if (l.heaps.get(h.pos) != null || l.getTransition(h.pos) != null) return -1;
		for (int what : WORTH) {
			for (int[] way : new int[][] {PathFinder.NEIGHBOURS4, PathFinder.NEIGHBOURS8}) {
				for (int d : way) {
					int cell = h.pos + d;
					if (cell >= 0 && cell < l.length() && l.map[cell] == what && l.insideMap(cell)) return cell;
				}
			}
		}
		return -1;
	}
}
