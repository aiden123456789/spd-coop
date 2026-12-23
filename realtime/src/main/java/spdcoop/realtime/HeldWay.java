package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;

/**
 * A movement key that is held against a cell. The original gives the order for a cell only once, so that
 * holding a key does not talk to a shopkeeper again and again. But when an enemy there dies and another
 * takes its place, or nobody does, the key means something new, and the player should not have to let go.
 * The same goes for rock that has been mined.
 */
public final class HeldWay {
	private int who;
	private boolean rock;

	/** The key just gave its order for this cell. */
	public void ordered(int cell) {
		who = in(cell);
		rock = rock(cell);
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
