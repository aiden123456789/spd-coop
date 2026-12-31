package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import spdcoop.api.Balance;
import spdcoop.realtime.logic.TurnScale;

/**
 * Enemy abilities whose cooldowns count turns. An enemy in real time acts several times a
 * second (each step, each wait for its attack), so each listed counter's one-step change is
 * rescaled to the seconds that passed since the enemy's previous turn. The list is data:
 * {@code enemy.turnCounters} in balance.json.
 */
public final class TurnCounters {
	record Counter(Field field, double step, boolean whole) {}

	private static final Map<Class<?>, List<Counter>> BY_CLASS = new ConcurrentHashMap<>();
	private static final Map<Class<?>, Boolean> HEALS = new ConcurrentHashMap<>();

	private TurnCounters() {}

	static boolean act(Mob m, float time, BooleanSupplier act) {
		List<Counter> list = BY_CLASS.computeIfAbsent(m.getClass(), TurnCounters::find);
		RtMob r = (RtMob) m;
		float last = r.spdcoop$lastTurn();
		r.spdcoop$lastTurn(time);
		// Some things take a creature no time, like DM-300's rocks from afar. It then goes on at once, which counts as a turn.
		double seconds = Float.isNaN(last) || time == last ? 1 : (time - last) * Combat.timeScale(m);
		r.spdcoop$turnSeconds((float) Math.max(0, seconds));
		boolean heals = HEALS.computeIfAbsent(m.getClass(), k -> Balance.get().healsEachTurn(k.getSimpleName()));
		int hpBefore = m.HP;
		if (list.isEmpty() && !heals) return act.getAsBoolean();
		double[] before = new double[list.size()];
		for (int i = 0; i < before.length; i++) before[i] = read(list.get(i).field, m);
		boolean result = act.getAsBoolean();
		for (int i = 0; i < before.length; i++) {
			Counter c = list.get(i);
			double after = read(c.field, m);
			double v = TurnScale.apply(before[i], after, c.step, seconds, c.whole, r.spdcoop$carry(c.field.getName()));
			if (v != after) write(c.field, m, v);
		}
		if (heals && m.HP > hpBefore) {
			// A per-turn heal: keep its rate per second, not per (shorter) turn.
			m.HP = (int) TurnScale.apply(hpBefore, m.HP, m.HP - hpBefore, seconds, true, r.spdcoop$carry("HP"));
		}
		return result;
	}

	private static List<Counter> find(Class<?> k) {
		List<Counter> out = new ArrayList<>();
		for (Class<?> c = k; c != null && Mob.class.isAssignableFrom(c); c = c.getSuperclass()) {
			for (Map.Entry<String, Double> e : Balance.get().turnCounters(c.getSimpleName()).entrySet()) {
				try {
					Field f = c.getDeclaredField(e.getKey());
					f.setAccessible(true);
					Class<?> t = f.getType();
					out.add(new Counter(f, e.getValue(), t == int.class || t == long.class || t == short.class));
				} catch (NoSuchFieldException x) {
					throw new IllegalStateException("balance.json names a missing field " + c.getSimpleName() + "." + e.getKey());
				}
			}
		}
		return out;
	}

	private static double read(Field f, Object o) {
		try {
			return ((Number) f.get(o)).doubleValue();
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void write(Field f, Object o, double v) {
		try {
			Class<?> t = f.getType();
			if (t == int.class) f.setInt(o, (int) Math.round(v));
			else if (t == long.class) f.setLong(o, Math.round(v));
			else if (t == float.class) f.setFloat(o, (float) v);
			else f.setDouble(o, v);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Checks that every listed field exists. Used by the headless check. */
	public static int checkAll(Iterable<Class<? extends Mob>> classes) {
		int n = 0;
		for (Class<? extends Mob> k : classes) n += find(k).size();
		return n;
	}
}
