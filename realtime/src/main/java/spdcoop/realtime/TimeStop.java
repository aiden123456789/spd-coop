package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * How long a hero can stop time for everybody else. In the original only what they do in it counts, so whoever stood still kept their
 * friends frozen for as long as they liked. A time bubble runs out by the clock here. The hourglass still goes by what they do, but with
 * friends on the floor a turn of doing nothing costs one as well.
 */
public final class TimeStop {
	/** Seconds for each turn. */
	public static final float TURN = 0.75f;

	/** The clock takes the turns of a bubble now, and not what the hero does. */
	private static boolean passing;
	/** When the hourglass last took anything. */
	private static final Map<TimekeepersHourglass.timeFreeze, Float> TOOK = new WeakHashMap<>();

	private TimeStop() {}

	/** Whether a bubble takes no notice of this, since the hero has only done something. */
	public static boolean ignores() { return RealTime.active() && !passing; }

	public static void took(TimekeepersHourglass.timeFreeze f) { if (RealTime.active()) TOOK.put(f, RealTime.real()); }

	/** Some time goes by for this hero, who is the current one. */
	static void pass(Hero h, float seconds, boolean friends) {
		Swiftthistle.TimeBubble bubble = h.buff(Swiftthistle.TimeBubble.class);
		if (bubble != null) {
			passing = true;
			try {
				bubble.processTime(seconds / TURN);
			} finally {
				passing = false;
			}
		}
		TimekeepersHourglass.timeFreeze glass = friends ? h.buff(TimekeepersHourglass.timeFreeze.class) : null;
		if (glass != null && RealTime.real() - TOOK.computeIfAbsent(glass, k -> RealTime.real()) >= TURN) glass.processTime(1);
	}
}
