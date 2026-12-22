package spdcoop.controller.logic;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Turns what a controller reports into actions: how far each is pushed, and when it goes down and up. */
public final class PadReader {
	/** Down from here on, and up again only below the second, so that a worn trigger doesn't flicker. */
	public static final float DOWN = 0.5f, UP = 0.35f;
	/** Seconds until a held direction repeats in a menu, and between repeats. */
	private static final float FIRST = 0.35f, NEXT = 0.11f;

	private final Map<PadAction, Float> values = new EnumMap<>(PadAction.class);
	private final Set<PadAction> down = EnumSet.noneOf(PadAction.class), pressed = EnumSet.noneOf(PadAction.class), released = EnumSet.noneOf(PadAction.class);
	private final Map<PadAction, Float> wait = new EnumMap<>(PadAction.class);
	private final Set<PadAction> repeats = EnumSet.noneOf(PadAction.class);

	/** {@code inputs}: how far each input is pushed, from 0 to 1. What is missing is at rest. */
	public void update(Map<String, Float> inputs, PadMap map, float seconds) {
		pressed.clear();
		released.clear();
		repeats.clear();
		for (PadAction a : PadAction.values()) {
			float v = 0;
			for (String i : map.inputs(a)) v = Math.max(v, inputs.getOrDefault(i, 0f));
			values.put(a, v);
			boolean was = down.contains(a), is = v >= (was ? UP : DOWN);
			if (is && !was) {
				down.add(a);
				pressed.add(a);
				repeats.add(a);
				wait.put(a, FIRST);
			} else if (!is && was) {
				down.remove(a);
				released.add(a);
			} else if (is) {
				float left = wait.get(a) - seconds;
				if (left <= 0) {
					repeats.add(a);
					left = NEXT;
				}
				wait.put(a, left);
			}
		}
	}

	public float value(PadAction a) { return values.getOrDefault(a, 0f); }
	public boolean pressed(PadAction a) { return pressed.contains(a); }
	public boolean released(PadAction a) { return released.contains(a); }
	public boolean held(PadAction a) { return down.contains(a); }
	/** Went down, or has been held long enough to count again. */
	public boolean repeats(PadAction a) { return repeats.contains(a); }

	/** -1 to 1 along one direction. */
	public float axis(PadAction less, PadAction more) { return value(more) - value(less); }
	/** -1, 0 or 1 when a menu should move. */
	public int step(PadAction less, PadAction more) { return (repeats(more) ? 1 : 0) - (repeats(less) ? 1 : 0); }
}
