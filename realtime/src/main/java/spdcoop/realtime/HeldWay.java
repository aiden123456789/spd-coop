package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;

/**
 * A movement key that is held against a cell. The original gives the order for a cell only once, so that
 * holding a key does not talk to a shopkeeper again and again. But when an enemy there dies and another
 * takes its place, or nobody does, the key means something new, and the player should not have to let go.
 * The same goes for rock that has been mined, and for a step that came to nothing: being hit, or seeing an enemy come,
 * makes the hero forget it.
 */
public final class HeldWay {
	private int who;
	private boolean rock;
	/** When the order was given. */
	private float at;

	/** Seconds without a step after which it is asked for again. In a network game the answer takes longer, and is waited for. */
	private static final float AGAIN = 0.1f;

	/** The key just gave its order for this cell. */
	public void ordered(int cell) {
		who = in(cell);
		rock = rock(cell);
		at = RealTime.shownTime();
	}

	/** Whether the hero stands idle although nothing is in the way of a step into this cell. */
	public boolean lost(int cell) {
		Hero h = Dungeon.hero;
		float now = RealTime.shownTime();
		if (h == null || h.curAction != null || h.rooted || h.paralysed > 0 || now >= at && now < at + AGAIN) return false;
		return NextInput.oneStep(h, cell) && Actor.findChar(cell) == null;
	}

	/** Whether somebody else is in the cell now than when the order was given, or nobody any more, or it was opened up. */
	public boolean changed(int cell) { return in(cell) != who || rock && !rock(cell); }

	private static boolean rock(int cell) { return Dungeon.level != null && cell >= 0 && cell < Dungeon.level.length() && Veins.rock(cell); }

	/** Who the hero sees there: 0 for nobody. */
	private static int in(int cell) {
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return 0;
		Char c = Actor.findChar(cell);
		return c == null || !c.isAlive() || c.invisible > 0 || !Dungeon.level.heroFOV[cell] ? 0 : c.id();
	}
}
