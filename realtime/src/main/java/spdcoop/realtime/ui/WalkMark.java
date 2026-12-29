package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import spdcoop.realtime.NextInput;
import spdcoop.realtime.RealTime;

/** The tile that the player's own hero is on the way to, in the light blue of a search, for a click as well as for keys and sticks. */
public final class WalkMark extends Image {
	/** The colour of the original's searched tiles. Those begin at 0.8 and shrink; this one stays, so it is fainter. */
	private static final int BLUE = 0xFF55AAFF;
	private static final float SOLID = 0.35f;
	/** Seconds it takes to come and go. */
	private static final float FADE = 0.12f;
	/**
	 * Seconds without a step after which the hero is taken to have stopped. Only for a window whose rules run elsewhere, which is
	 * not told what the hero plans. A step in a fight takes a turn, and may first wait for one to end.
	 */
	private static final float STOPPED = 0.8f, STOPPED_IN_FIGHT = 1.8f;

	private static int cell = -1, last = -1;
	private static float still;

	private float shown;

	public WalkMark() {
		super(TextureCache.createSolid(BLUE));
		scale.set(DungeonTilemap.SIZE);
		cell = -1;
		alpha(0);
		visible = false;
	}

	/** The player sends their hero to this cell. What is no walk, such as striking somebody, takes the mark away. */
	public static void to(int to) {
		cell = walk(to) ? to : -1;
		last = Dungeon.hero == null ? -1 : Dungeon.hero.pos;
		still = 0;
	}

	private static boolean walk(int to) {
		Hero h = Dungeon.hero;
		Level l = Dungeon.level;
		if (h == null || l == null || !h.isAlive() || to == h.pos || to < 0 || to >= l.length()) return false;
		if (!l.visited[to] && !l.mapped[to] && !l.heroFOV[to]) return false; // that would tell what is there
		if (!l.passable[to] && !l.avoid[to]) return false;
		return Actor.findChar(to) == null || !l.heroFOV[to];
	}

	private static boolean goesOn() {
		Hero h = Dungeon.hero;
		if (cell < 0 || h == null || Dungeon.level == null || cell >= Dungeon.level.length() || !h.isAlive()) return false;
		boolean moving = h.sprite != null && h.sprite.isMoving;
		if (h.pos == cell) return moving;
		if (RealTime.replica == null) return moving || h.curAction != null && h.curAction.dst == cell || NextInput.pending() == cell;
		if (h.pos != last || moving) still = 0;
		last = h.pos;
		return (still += Game.elapsed) < (RealTime.showsFight() ? STOPPED_IN_FIGHT : STOPPED);
	}

	@Override
	public void update() {
		super.update();
		if (goesOn()) {
			PointF at = DungeonTilemap.tileToWorld(cell);
			if (at.x != x || at.y != y) shown = Math.min(shown, SOLID / 2); // on to another tile
			x = at.x;
			y = at.y;
			shown = Math.min(SOLID, shown + SOLID * Game.elapsed / FADE);
		} else {
			cell = -1;
			shown = Math.max(0, shown - SOLID * Game.elapsed / FADE);
		}
		visible = shown > 0;
		alpha(shown);
	}
}
