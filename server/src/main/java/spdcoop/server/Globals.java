package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.utils.PathFinder;
import com.watabou.utils.SparseArray;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import spdcoop.realtime.RtActor;
import spdcoop.realtime.RtMob;

/**
 * One room's share of the game's mutable static state. A room installs its share before a step
 * and harvests it afterwards, so a single copy of the game can run several floors in turn.
 * {@code docs/05-room-runtime.md} records why swapping was chosen over loading the game once
 * per room, and the audit behind this list.
 *
 * <p>Every handle into {@link Actor} lives here and nowhere else. {@code all}, {@code chars},
 * {@code ids}, {@code now} and {@code current} are private, so none of them can be reached from
 * another package directly. Running the turns themselves is {@code spdcoop.realtime.RealTime}'s job.
 */
public final class Globals {

	private static final Field ALL = handle(Actor.class, "all");
	private static final Field CHARS = handle(Actor.class, "chars");
	private static final Field IDS = handle(Actor.class, "ids");
	private static final Field NOW = handle(Actor.class, "now");
	private static final Field CURRENT = handle(Actor.class, "current");

	private final int depth;
	private final int branch;
	private final Level level;
	private Hero hero;

	private final QuickSlot quickslot;
	private final SparseArray<ArrayList<Item>> droppedItems;

	private HashSet<Actor> all;
	private HashSet<Char> chars;
	private SparseArray<Actor> ids;
	private Actor current;
	private float now;

	/**
	 * Claims the state the game is in right now as this room's, and remembers the depth, branch,
	 * floor and hero that room will put back in their place. Construct this immediately after the
	 * room's actors have been registered with {@link Actor#init()}, before anything else touches
	 * the statics.
	 */
	public Globals(int depth, int branch, Level level, Hero hero) {
		this.depth = depth;
		this.branch = branch;
		this.level = level;
		this.hero = hero;
		quickslot = Dungeon.quickslot;
		droppedItems = Dungeon.droppedItems;
		harvest();
	}

	/** The hero this room shows the rules between turns, for when the first one leaves. */
	void hero(Hero h) { hero = h; }

	/** Pushes this room in: its floor becomes current and its actors become the ones to act. */
	public void install() {
		write(ALL, null, all);
		write(CHARS, null, chars);
		write(IDS, null, ids);
		write(CURRENT, null, current);
		writeFloat(NOW, null, now);
		Dungeon.depth = depth;
		Dungeon.branch = branch;
		Dungeon.level = level;
		Dungeon.hero = hero;
		Dungeon.quickslot = quickslot;
		Dungeon.droppedItems = droppedItems;
		PathFinder.setMapSize(level.width(), level.height());
	}

	/** Takes whatever the step left behind back out, for the room that runs next. */
	public void harvest() {
		all = (HashSet<Actor>) read(ALL, null);
		chars = (HashSet<Char>) read(CHARS, null);
		ids = (SparseArray<Actor>) read(IDS, null);
		current = (Actor) read(CURRENT, null);
		now = readFloat(NOW, null);
	}

	/**
	 * Hands out empty turn queues, so that the room built next starts with nothing to do.
	 * The game's own {@link Actor#clear()} empties the collections <em>in place</em>, and a room
	 * that has already claimed them would lose its actors that way; each new room gets new sets.
	 */
	public static void fresh() {
		write(ALL, null, new HashSet<Actor>());
		write(CHARS, null, new HashSet<Char>());
		write(IDS, null, new SparseArray<Actor>());
		write(CURRENT, null, null);
		writeFloat(NOW, null, 0f);
	}

	/**
	 * Takes a creature and its effects off the current floor's queue. {@link Actor#remove} is for the
	 * dead: it ends every effect. This is for one that goes on elsewhere. Their times are then what is
	 * left, and stay that way if this is called again.
	 */
	static void take(Char c) {
		if (!((HashSet<Actor>) read(ALL, null)).contains(c)) return;
		moved(c, -Actor.now());
		c.clearTime();
		List<Actor> parts = new ArrayList<>(c.buffs());
		parts.add(c);
		for (Actor a : parts) {
			((HashSet<Actor>) read(ALL, null)).remove(a);
			((SparseArray<Actor>) read(IDS, null)).remove(a.id());
			((RtActor) a).spdcoop$parked(false);
		}
		((HashSet<Char>) read(CHARS, null)).remove(c);
	}

	/** An enemy or ally from another floor has joined the queue here: its own times count from this floor's clock now, as those of the game do. */
	static void arrived(Char c) { moved(c, Actor.now()); }

	private static void moved(Char c, float by) {
		if (!(c instanceof RtMob m)) return;
		m.spdcoop$turn().clear();
		m.spdcoop$gate().move(by);
		m.spdcoop$lastTurn(m.spdcoop$lastTurn() + by);
	}

	/** Sets the current floor's clock. For a window that shows a floor it does not run. */
	static void now(float now) { writeFloat(NOW, null, now); }

	/** Runs {@code what} as if no actor had an id yet, and then forgets the ids it gave out. */
	static void apart(Runnable what) {
		Object own = read(IDS, null);
		write(IDS, null, new SparseArray<Actor>());
		try {
			what.run();
		} finally {
			write(IDS, null, own);
		}
	}

	private static Field handle(Class<?> owner, String name) {
		try {
			Field f = owner.getDeclaredField(name);
			f.setAccessible(true);
			return f;
		} catch (NoSuchFieldException e) {
			throw new ExceptionInInitializerError(e);
		}
	}

	private static Object read(Field f, Object owner) {
		try {
			return f.get(owner);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void write(Field f, Object owner, Object value) {
		try {
			f.set(owner, value);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private static float readFloat(Field f, Object owner) {
		try {
			return f.getFloat(owner);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void writeFloat(Field f, Object owner, float value) {
		try {
			f.setFloat(owner, value);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}
}