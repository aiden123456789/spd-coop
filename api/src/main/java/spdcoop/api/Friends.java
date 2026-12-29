package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.watabou.utils.PathFinder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Whom something that is meant for a friend goes to, such as a blessing: the other players in sight to begin with, then
 * the allies, the nearest first, and then the player's own hero. Any cell can still be picked by hand.
 */
public final class Friends {
	/** Whom it can go to. A host sends the number of one of these, so new ones go to the end. */
	public enum Aim {
		/** A friend, or the hero. */
		ANYONE,
		/** The same, but only somebody within arm's reach. */
		BESIDE,
		/** A friend, and never the hero. */
		OTHERS,
		/** A friend or the hero, and after them the enemies, to whom it does something else. */
		ANYONE_OR_FOE,
		/** A friend, and after them the enemies. */
		OTHERS_OR_FOE,
		/** A friend who is hurt, or else an enemy, or else a friend all the same. */
		HURT_OR_FOE,
		/** A friend, and never the hero, or else a free place. */
		OTHERS_OR_PLACE,
		/** Where an ally is sent: at an enemy, or else back to the hero, or to any place. */
		SEND;

		private boolean self() { return this == ANYONE || this == BESIDE || this == ANYONE_OR_FOE || this == SEND; }
		private boolean foes() { return this == SEND || this == ANYONE_OR_FOE || this == OTHERS_OR_FOE || this == HURT_OR_FOE; }

		/** What a host says of this. */
		public int code() { return ordinal() + 1; }
		/** What a host has said. One this version does not know is for anyone. */
		public static Aim of(int code) { return code < 1 || code > values().length ? ANYONE : values()[code - 1]; }
	}

	private static CellSelector.Listener asking;
	private static Aim aim = Aim.ANYONE;
	private static int picked;

	private Friends() {}

	/** What asks here is for a friend. It begins with the first of them again. */
	public static CellSelector.Listener ask(CellSelector.Listener l) { return ask(l, Aim.ANYONE); }

	public static CellSelector.Listener ask(CellSelector.Listener l, Aim whom) {
		aim = whom;
		asking = l;
		picked = -1;
		return l;
	}

	/** What asks here is for enemies, or for a place. The game uses one listener for all wands, and one for all that is thrown. */
	public static CellSelector.Listener plain(CellSelector.Listener l) {
		if (asking == l) asking = null;
		return l;
	}

	public static boolean wants(CellSelector.Listener l) { return l != null && l == asking; }

	/** Whom the last thing that asked can go to. */
	public static Aim aim() { return aim; }

	/** Whether that is what the player is being asked for now. */
	public static boolean asks(CellSelector s) { return s != null && wants(s.listener); }

	/** Everyone it could go to, in the order that a button goes through them. */
	public static List<Char> all() {
		List<Char> out = new ArrayList<>();
		Hero me = Dungeon.hero;
		if (me == null || Dungeon.level == null || !me.isAlive()) return out;
		List<Char> foes = new ArrayList<>();
		for (Char c : Actor.chars()) {
			if (c == me || !c.isAlive() || c.pos < 0 || !Dungeon.level.heroFOV[c.pos] || aim == Aim.BESIDE && !Dungeon.level.adjacent(me.pos, c.pos)) continue;
			if (c.alignment == Char.Alignment.ALLY) {
				if (aim != Aim.SEND) out.add(c);
			} else if (aim.foes() && c.alignment == Char.Alignment.ENEMY && c.invisible <= 0) foes.add(c);
		}
		Comparator<Char> near = Comparator.<Char>comparingInt(c -> Dungeon.level.distance(me.pos, c.pos)).thenComparingInt(Char::id);
		out.sort(Comparator.<Char>comparingInt(Friends::rank).thenComparing(near));
		if (aim.self()) {
			int at = 0;
			while (at < out.size() && rank(out.get(at)) < 2) at++;
			out.add(at, me);
		}
		foes.sort(near);
		out.addAll(aim == Aim.SEND ? 0 : out.size(), foes);
		return out;
	}

	/** Whether a place will do as well as somebody. */
	public static boolean places() { return aim == Aim.OTHERS_OR_PLACE || aim == Aim.SEND; }

	/** Whether it goes to where they stand, no matter what is in the way and what it came from. */
	public static boolean straight(Char c) { return c.alignment == Char.Alignment.ALLY || aim == Aim.SEND; }

	/** A free place beside the hero for what needs one, or -1. */
	public static int place() {
		Hero me = Dungeon.hero;
		if (aim != Aim.OTHERS_OR_PLACE || me == null || Dungeon.level == null) return -1;
		for (int way : PathFinder.CIRCLE8) if (free(me.pos + way)) return me.pos + way;
		return -1;
	}

	private static boolean free(int cell) {
		return Dungeon.level.insideMap(cell) && Dungeon.level.heroFOV[cell] && Dungeon.level.passable[cell] && !Dungeon.level.avoid[cell] && Actor.findChar(cell) == null;
	}

	/** Players come first. A ward or a log is an ally too, but the last to need a blessing. */
	private static int rank(Char c) { return c instanceof Hero ? 0 : Char.hasProp(c, Char.Property.IMMOVABLE) ? 2 : 1; }

	/** Who is picked now. Null if there is nobody. */
	public static Char target() {
		List<Char> all = all();
		for (Char c : all) if (c.id() == picked) return c;
		return first(all);
	}

	private static Char first(List<Char> all) {
		if (aim == Aim.HURT_OR_FOE) {
			for (Char c : all) if (c.alignment == Char.Alignment.ALLY && c.HP < c.HT) return c;
			for (Char c : all) if (c.alignment == Char.Alignment.ENEMY) return c;
		}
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
