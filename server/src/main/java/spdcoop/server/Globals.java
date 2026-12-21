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
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;

/**
 * One room's share of the game's mutable static state. A room installs its share before a step
 * and harvests it afterwards, so a single copy of the game can run several floors in turn.
 * {@code docs/05-room-runtime.md} records why swapping was chosen over loading the game once
 * per room, and the audit behind this list.
 *
 * <p>Every handle into {@link Actor} lives here and nowhere else. {@code all}, {@code chars},
 * {@code ids}, {@code now} and {@code current} are private, {@code time} is private and
 * {@code act()} is protected, so none of them can be reached from another package directly -
 * and a dedicated server has no loader to mixin its way to them either. {@code testkit}'s
 * {@code ActorAccess} mixin covers the same ground for a window that does have one.
 */
public final class Globals {

	private static final Field ALL = handle(Actor.class, "all");
	private static final Field CHARS = handle(Actor.class, "chars");
	private static final Field IDS = handle(Actor.class, "ids");
	private static final Field NOW = handle(Actor.class, "now");
	private static final Field CURRENT = handle(Actor.class, "current");
	private static final Field TIME = handle(Actor.class, "time");
	private static final Method ACT = method(Actor.class, "act");

	private final int depth;
	private final int branch;
	private final Level level;
	private final Hero hero;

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

	// ---- the turn queue, as the game holds it right now ----

	@SuppressWarnings("unchecked")
	public static HashSet<Actor> actors() {
		return (HashSet<Actor>) read(ALL, null);
	}

	@SuppressWarnings("unchecked")
	public static HashSet<Char> chars() {
		return (HashSet<Char>) read(CHARS, null);
	}

	public static float time(Actor a) {
		return readFloat(TIME, a);
	}

	/** Puts an actor's turn further out, the way {@code Actor.spend} does. */
	public static void spendTo(Actor a, float t) {
		writeFloat(TIME, a, t);
	}

	public static void setNow(float t) {
		writeFloat(NOW, null, t);
	}

	public static void setCurrent(Actor a) {
		write(CURRENT, null, a);
	}

	/** Runs one actor's turn. A rule that throws is rethrown as itself, not wrapped. */
	public static void act(Actor a) {
		try {
			ACT.invoke(a);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		} catch (InvocationTargetException e) {
			Throwable cause = e.getCause();
			if (cause instanceof RuntimeException unchecked) throw unchecked;
			if (cause instanceof Error error) throw error;
			throw new IllegalStateException(cause);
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

	private static Method method(Class<?> owner, String name) {
		try {
			Method m = owner.getDeclaredMethod(name);
			m.setAccessible(true);
			return m;
		} catch (NoSuchMethodException e) {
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