package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Whom something that is meant for a friend goes to, such as a blessing: the player's own hero to begin with,
 * then the other heroes in sight and then the allies, the nearest first. What only works at arm's length goes no further than that. Any cell can still be picked by hand.
 */
public final class Friends {
	private static CellSelector.Listener asking;
	private static int picked;
	/** Only who stands beside the hero can be picked. */
	private static boolean near;

	private Friends() {}

	/** What asks here is for a friend. It begins with the hero again. */
	public static CellSelector.Listener ask(CellSelector.Listener l) { return ask(l, false); }

	/** The same, for what may only reach somebody beside the hero. */
	public static CellSelector.Listener ask(CellSelector.Listener l, boolean beside) {
		near = beside;
		asking = l;
		picked = -1;
		return l;
	}

	public static boolean wants(CellSelector.Listener l) { return l != null && l == asking; }

	/** Whether what was asked last only reaches who stands beside the hero. */
	public static boolean beside() { return near; }

	/** Whether that is what the player is being asked for now. */
	public static boolean asks(CellSelector s) { return s != null && wants(s.listener); }

	/** Everyone it could go to, in the order that a button goes through them. */
	public static List<Char> all() {
		List<Char> out = new ArrayList<>();
		Hero me = Dungeon.hero;
		if (me == null || Dungeon.level == null || !me.isAlive()) return out;
		for (Char c : Actor.chars()) if (c != me && inSight(c) && (!near || Dungeon.level.adjacent(me.pos, c.pos))) out.add(c);
		out.sort(Comparator.<Char>comparingInt(c -> c instanceof Hero ? 0 : 1).thenComparingInt(c -> Dungeon.level.distance(me.pos, c.pos)).thenComparingInt(Char::id));
		out.add(0, me);
		return out;
	}

	private static boolean inSight(Char c) { return c.isAlive() && c.alignment == Char.Alignment.ALLY && c.pos >= 0 && Dungeon.level.heroFOV[c.pos]; }

	/** Who is picked now. Null only without a hero. */
	public static Char target() {
		List<Char> all = all();
		for (Char c : all) if (c.id() == picked) return c;
		return all.isEmpty() ? null : all.get(0);
	}

	/** To the next one (1) or the one before (-1). */
	public static Char next(int dir) {
		List<Char> all = all();
		return all.isEmpty() ? null : pick(all.get(Math.floorMod(all.indexOf(target()) + dir, all.size())));
	}

	/** To the next one that way, or null if there is none. */
	public static Char toward(float x, float y) {
		Char now = target();
		if (now == null) return null;
		List<TargetStep.Foe> at = new ArrayList<>();
		int w = Dungeon.level.width(), me = Dungeon.hero.pos;
		List<Char> all = all();
		for (Char c : all) at.add(new TargetStep.Foe(c.id(), c.pos % w - me % w, c.pos / w - me / w));
		int id = TargetStep.next(at, now.id(), x, y);
		for (Char c : all) if (c.id() == id) return pick(c);
		return null;
	}

	private static Char pick(Char c) {
		picked = c.id();
		return c;
	}
}
