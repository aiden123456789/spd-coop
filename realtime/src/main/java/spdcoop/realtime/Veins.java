package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/** Gold in the walls. In the caves it looks just as it does in the blacksmith's mine, but only there can it be mined. */
public final class Veins {
	private Veins() {}

	/** The hero goes for this cell. With the pickaxe and the wrong gold, the original does nothing and does not say why. */
	public static void wanted(Hero h, int cell) {
		if (RealTime.replica != null || !(Dungeon.level instanceof CavesLevel) || Dungeon.level instanceof MiningLevel) return;
		if (cell < 0 || cell >= Dungeon.level.length() || Dungeon.level.map[cell] != Terrain.WALL_DECO) return;
		if (!Blacksmith.Quest.given() || Blacksmith.Quest.completed() || h.belongings.getItem(Pickaxe.class) == null) return;
		GLog.w("This gold can't be mined. The blacksmith's mine is down the ladder in his workshop.");
	}

	/** Whether a pickaxe opens this cell. */
	public static boolean rock(int cell) {
		if (!(Dungeon.level instanceof MiningLevel)) return false;
		int t = Dungeon.level.map[cell];
		return t == Terrain.WALL || t == Terrain.WALL_DECO || t == Terrain.MINE_CRYSTAL || t == Terrain.MINE_BOULDER;
	}
}
