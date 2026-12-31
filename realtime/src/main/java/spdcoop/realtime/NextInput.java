package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import spdcoop.realtime.ui.WalkMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;

/**
 * The player's latest wish counts, and takes the place of the one before it. The original takes no
 * orders while the hero is busy, which here is most of the time: a click only stopped a walk, and a
 * tapped key did nothing. Now either says what the hero does when their turn is over.
 */
public final class NextInput {
	/** Seconds a click is remembered while something runs that has to end by itself, such as opening a chest. */
	static final float REMEMBER = 2;

	private static int cell = -1;
	private static float left;

	private NextInput() {}

	/** Solo play only: a host is told of every click at once, and does the same there. */
	public static boolean applies() {
		return RealTime.active() && RealTime.replica == null && Dungeon.hero != null && Dungeon.hero.isAlive() && Dungeon.level != null;
	}

	/** Whether the hero is taking a turn, or has something planned that has not begun. */
	public static boolean busy(Hero h) { return !h.ready || h.curAction != null; }

	/** Whether what comes after this turn can still be chosen: nothing half done, and not held fast. */
	public static boolean open(Hero h) {
		return h.isAlive() && h.paralysed <= 0 && (h.ready || !((RtActor) h).spdcoop$parked());
	}

	/** The hero does this as soon as they can, instead of what they were going to do. */
	public static void click(int to) {
		Hero h = Dungeon.hero;
		QuickKeys.clear();
		clear();
		if (to < 0 || to >= Dungeon.level.length()) return;
		if (open(h)) {
			start(h, to);
		} else {
			cell = to;
			left = REMEMBER;
			WalkMark.to(to);
		}
	}

	/** Whether going to this cell is a single step onto open floor, and nothing else happens there than picking something up or taking the stairs. */
	static boolean oneStep(Hero h, int cell) {
		Level l = Dungeon.level;
		if (l == null || cell < 0 || cell >= l.length() || !l.adjacent(h.pos, cell) || !l.passable[cell] || l.pit[cell]) return false;
		Heap heap = l.heaps.get(cell);
		return heap == null || heap.type == Heap.Type.HEAP;
	}

	/** Whether the hero is about to take a single step. Being hit, or an enemy coming into sight, does not undo that. */
	public static boolean stepping(Hero h) {
		HeroAction a = h.curAction;
		return h.isAlive() && h.paralysed <= 0 && (a instanceof HeroAction.Move || a instanceof HeroAction.PickUp || a instanceof HeroAction.LvlTransition) && oneStep(h, a.dst);
	}

	/** What the hero was going to do next is off. A turn already begun still ends. */
	public static void drop(Hero h) {
		clear();
		if (!open(h)) return;
		h.interrupt();
		h.curAction = null;
	}

	public static void clear() { cell = -1; }

	/** The cell of a click that has to wait for something to end by itself, or -1. */
	public static int pending() { return cell; }

	/** Called every frame. */
	public static void frame(float elapsed) {
		if (cell < 0) return;
		Hero h = Dungeon.hero;
		if (h == null || !h.isAlive() || (left -= elapsed) <= 0) {
			clear();
			return;
		}
		if (!open(h)) return;
		int to = cell;
		clear();
		if (to < Dungeon.level.length()) start(h, to);
	}

	private static void start(Hero h, int to) {
		if (h.handle(to)) begin(h);
	}

	/** The hero has a new plan: it starts when their turn is over, and being hit before then does not undo it. */
	public static void begin(Hero h) {
		((RtHero) h).spdcoop$asked(h.curAction);
		h.next();
	}
}
