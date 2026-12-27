package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.PointF;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Effects that belong to no creature's sprite: beams, lightning, particles and so on. The rules make them on the host,
 * where nothing is drawn, so it tells the windows, and they make the same ones. They travel as a
 * {@code Pose} whose name starts with {@link #PREFIX}; its creature is the hero that the rules were about.
 *
 * <p>A place is five numbers: the creature it belongs to or 0, where it is in pixels of the world, and how far that is
 * from the middle of the creature. A window puts it at the creature, which may be in the middle of a step there.
 */
public final class Fx {
	public static final String PREFIX = "fx:";
	/** Kind of beam, from, to. */
	public static final String BEAM = PREFIX + "beam";
	/** From, to, and so on for every arc. */
	public static final String LIGHTNING = PREFIX + "lightning";
	/** Kind of chain, from, to. */
	public static final String CHAINS = PREFIX + "chains";
	/** Type of magic missile, from, to. */
	public static final String MISSILE = PREFIX + "missile";
	/** Place, rays, radius, color, whether it is light, milliseconds. */
	public static final String FLARE = PREFIX + "flare";
	/** Place, width, height, direction, cone, color, amount, milliseconds between two. The angles are bits of floats. */
	public static final String SPLASH = PREFIX + "splash";
	/** Creature, where the blow came from, damage. */
	public static final String BLOOD = PREFIX + "blood";
	/** Creature or 0, cell, angle as the bits of a float. */
	public static final String WOUND = PREFIX + "wound", SURPRISE = PREFIX + "surprise";
	/** Place. */
	public static final String IDENTIFY = PREFIX + "identify";
	/** Creature, icon, and red, green and blue as bits of floats. */
	public static final String SPELL = PREFIX + "spell";
	/** Creature, picture, whether it glows, color of the glow. */
	public static final String ENCHANT = PREFIX + "enchant";
	/** Creature, picture before, picture after. */
	public static final String TRANSMUTE = PREFIX + "transmute", TALENTS = PREFIX + "talents";
	/** Cell, radius as the bits of a float, color or -1. */
	public static final String BLAST = PREFIX + "blast";
	/** Cell. */
	public static final String RIPPLE = PREFIX + "ripple";
	/** Creature, from cell, to cell. */
	public static final String PUSH = PREFIX + "push";
	/** Color, whether it is light, whether it is for everybody who sees the hero. */
	public static final String FLASH = PREFIX + "flash";
	/** Strength and seconds as bits of floats, whether it is for everybody who sees the hero. */
	public static final String SHAKE = PREFIX + "shake";
	/** Cell, what it looked like. Something hidden there comes to light. */
	public static final String DISCOVER = PREFIX + "discover";
	/** A boss is dead, which is written across the screen. */
	public static final String SLAIN = PREFIX + "slain";
	/** The hero has gained a level. */
	public static final String STARS = PREFIX + "stars";
	/** What is emitted follows. How, place, width, height, milliseconds between two, amount. */
	public static final String EMIT = PREFIX + "emit ";

	/** How particles are spread: over a place, under everything on the floor there, or as the sprite of a creature does it. */
	public static final int OVER = 0, FLOOR = 1, BODY = 2, BOTTOM = 3;

	/** Pixels of the world to a cell. */
	public static final int CELL = 16;
	/** Numbers in a place. */
	public static final int PLACE = 5;

	private static final String SPECK = "speck ";
	private static final String GAME = "com.shatteredpixel.shatteredpixeldungeon.";
	private static final Map<Emitter.Factory, String> NAMES = new IdentityHashMap<>();
	private static final Map<String, Emitter.Factory> FACTORIES = new HashMap<>();

	private Fx() {}

	/** The middle of a creature. The rules may still move it a little, or pass it on. */
	public static final class Middle extends PointF {
		final int actor;
		private final float midX, midY;

		public Middle(Char c, Level level) {
			super((c.pos % level.width() + 0.5f) * CELL, (c.pos / level.width() + 0.5f) * CELL);
			actor = c.id();
			midX = x;
			midY = y;
		}
	}

	/** Writes a place from {@code at} on, and returns where the next number goes. */
	public static int place(int[] out, int at, PointF p) {
		Middle m = p instanceof Middle is ? is : null;
		out[at] = m == null ? 0 : m.actor;
		out[at + 1] = Math.round(p.x);
		out[at + 2] = Math.round(p.y);
		out[at + 3] = m == null ? 0 : Math.round(m.x - m.midX);
		out[at + 4] = m == null ? 0 : Math.round(m.y - m.midY);
		return at + PLACE;
	}

	/** These particles are all made in one place, and only that knows which they are. */
	public static void speck(Emitter.Factory f, int type, boolean light) { NAMES.putIfAbsent(f, SPECK + type + (light ? " light" : "")); }

	/** What the windows know these particles by: the constant of the game that holds them. Null if there is none. */
	public static String name(Emitter.Factory f) {
		String known = NAMES.get(f);
		if (known != null) return known;
		Class<?> in = f.getClass().getEnclosingClass();
		if (in == null || !in.getName().startsWith(GAME)) return null;
		for (Field c : in.getDeclaredFields()) {
			if (get(c) != f) continue;
			String name = in.getName().substring(GAME.length()) + " " + c.getName();
			NAMES.put(f, name);
			return name;
		}
		return null;
	}

	/** The particles of that name, or null if this game has none. */
	public static Emitter.Factory factory(String name) {
		if (name.startsWith(SPECK)) {
			String[] s = name.split(" ");
			return Speck.factory(Integer.parseInt(s[1]), s.length > 2);
		}
		return FACTORIES.computeIfAbsent(name, n -> {
			int gap = n.indexOf(' ');
			if (gap < 0) return null;
			try {
				return get(Class.forName(GAME + n.substring(0, gap)).getDeclaredField(n.substring(gap + 1)));
			} catch (ReflectiveOperationException e) {
				return null;
			}
		});
	}

	private static Emitter.Factory get(Field f) {
		if (!java.lang.reflect.Modifier.isStatic(f.getModifiers()) || !Emitter.Factory.class.isAssignableFrom(f.getType())) return null;
		try {
			f.setAccessible(true);
			return (Emitter.Factory) f.get(null);
		} catch (IllegalAccessException e) {
			return null;
		}
	}
}
