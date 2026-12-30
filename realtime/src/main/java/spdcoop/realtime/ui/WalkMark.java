package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import spdcoop.realtime.NextInput;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.Settings;

/**
 * The tile that the player's own hero is on the way to, or that the enemy they attack stands on, in the light blue of a search. For
 * clicks, keys and sticks alike. The player can switch it off.
 */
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

	/** Seconds that an enemy stays marked after each blow or shot. */
	private static final float BLOW = 0.6f;

	private static int cell = -1, last = -1;
	/** Who the hero is told to attack or has just struck at. The mark goes where they go. */
	private static Char target;
	private static boolean ordered;
	private static float still, blow;

	private float shown;

	public WalkMark() {
		super(TextureCache.createSolid(BLUE));
		scale.set(DungeonTilemap.SIZE);
		clear();
		alpha(0);
		visible = false;
	}

	private static void clear() {
		cell = -1;
		target = null;
		ordered = false;
		blow = 0;
	}

	/** The player sends their hero to this cell, or at the enemy there. What is neither takes the mark away. */
	public static void to(int to) {
		clear();
		target = enemy(to);
		ordered = target != null;
		if (ordered) cell = to;
		else if (walk(to)) cell = to;
		last = Dungeon.hero == null ? -1 : Dungeon.hero.pos;
		still = 0;
	}

	/** The hero strikes or shoots at this cell, told to or by themselves. */
	public static void struck(int at) {
		Char c = enemy(at);
		if (c == null) return;
		if (c != target) {
			clear();
			target = c;
		}
		cell = at;
		blow = BLOW;
		if (RealTime.replica != null) ordered = false; // that was it
	}

	/** Whoever can be seen there and would be attacked, or null. */
	private static Char enemy(int at) {
		Level l = Dungeon.level;
		if (Dungeon.hero == null || l == null || !Dungeon.hero.isAlive() || at < 0 || at >= l.length() || !l.heroFOV[at]) return null;
		return Actor.findChar(at) instanceof Mob m && !m.heroShouldInteract() ? m : null;
	}

	private static boolean walk(int to) {
		Hero h = Dungeon.hero;
		Level l = Dungeon.level;
		if (h == null || l == null || !h.isAlive() || to == h.pos || to < 0 || to >= l.length()) return false;
		if (!l.visited[to] && !l.mapped[to] && !l.heroFOV[to]) return false; // that would tell what is there
		if (!l.passable[to] && !l.avoid[to]) return false;
		return Actor.findChar(to) == null || !l.heroFOV[to];
	}

	/** The cell that is marked now, or -1. */
	public static int marked() { return goesOn() ? cell : -1; }

	private static boolean goesOn() {
		Hero h = Dungeon.hero;
		if (cell < 0 || h == null || Dungeon.level == null || cell >= Dungeon.level.length() || !h.isAlive()) return false;
		boolean moving = h.sprite != null && h.sprite.isMoving;
		if (target != null) {
			if (!target.isAlive() || target.pos < 0 || target.pos >= Dungeon.level.length() || !Dungeon.level.heroFOV[target.pos]) return false;
			boolean waits = NextInput.pending() == cell;
			cell = target.pos;
			blow -= Game.elapsed;
			return blow > 0 || ordered && (RealTime.replica == null ? waits || h.curAction instanceof HeroAction.Attack a && a.target == target : lately(h, moving));
		}
		if (h.pos == cell) return moving;
		if (RealTime.replica == null) return moving || h.curAction != null && h.curAction.dst == cell || NextInput.pending() == cell;
		return lately(h, moving);
	}

	/** Whether an order that only the host knows about is still being carried out, as far as can be told. */
	private static boolean lately(Hero h, boolean moving) {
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
			clear();
			shown = Math.max(0, shown - SOLID * Game.elapsed / FADE);
		}
		visible = shown > 0 && Settings.targetTile();
		alpha(shown);
	}
}
