package spdcoop.controller.logic;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import spdcoop.controller.logic.PadAction.Kind;

/**
 * Turns what a controller reports into actions: how far each is pushed, and when it goes down and up.
 *
 * <p>An action that is held or double tapped goes down when that is so, and up when the button does. Where a button can also be
 * held for something, a press of it counts as it is let go. Where it can be double tapped a press waits for the second tap,
 * unless that one only goes on with what the first began.
 */
public final class PadReader {
	/** Down from here on, and up again only below the second, so that a worn trigger doesn't flicker. */
	public static final float DOWN = 0.5f, UP = 0.35f;
	/** Seconds until a held direction repeats in a menu, and between repeats, at the usual speed. */
	private static final float FIRST = 0.35f, NEXT = 0.11f;

	/** Seconds until a button counts as held, and the longest time between two taps that belong together. */
	static final float HOLD = 0.35f, AGAIN = 0.3f;

	private static final PadAction[] ALL = PadAction.values();

	/** What is going on with one button. */
	private static final class Button {
		boolean down;
		/** How long it has been down, or up. */
		float time;
		/** It is not clear yet whether this is a press. */
		boolean open;
		/** One tap was made that a second could follow. */
		boolean tapped;
		/** What is down until the button is let go. */
		Set<PadAction> does = EnumSet.noneOf(PadAction.class);
	}

	private final Map<String, Button> all = new HashMap<>();
	private Predicate<PadAction> live = a -> true;

	private final float[] values = new float[ALL.length];
	private final Set<PadAction> down = EnumSet.noneOf(PadAction.class), pressed = EnumSet.noneOf(PadAction.class), released = EnumSet.noneOf(PadAction.class);
	private final Map<PadAction, Float> wait = new EnumMap<>(PadAction.class);
	private final Set<PadAction> repeats = EnumSet.noneOf(PadAction.class);
	/** The same for everything that is not a stick or a trigger, and null in that one itself. */
	private final PadReader buttons;
	/** How much longer or shorter than usual those times are. */
	private float slower = 1;

	public PadReader() { this(true); }

	private PadReader(boolean whole) { buttons = whole ? new PadReader(false) : null; }

	/** Which of the actions that are held or double tapped would do something now. The others do not make a press wait. */
	public void live(Predicate<PadAction> live) { this.live = live; }

	/** Something else is on the screen now: what was begun with a button and not finished is off. What is down stays down. */
	public void forget() { for (Button b : all.values()) b.open = b.tapped = false; }

	private Set<PadAction> buttons(Map<String, Float> inputs, PadMap map, float seconds) {
		Set<PadAction> on = EnumSet.noneOf(PadAction.class);
		for (Map.Entry<String, Float> e : inputs.entrySet()) if (e.getValue() >= DOWN) all.computeIfAbsent(e.getKey(), k -> new Button());
		all.forEach((name, b) -> {
			boolean was = b.down;
			b.down = inputs.getOrDefault(name, 0f) >= (was ? UP : DOWN);
			if (b.down != was) {
				if (b.down) down(name, b, map);
				else up(name, b, map, on);
				b.time = 0;
			} else {
				b.time += seconds;
				if (b.open && b.down && b.time >= HOLD) {
					List<PadAction> hold = live(map, name, Kind.HOLD);
					b.open = false;
					b.does.addAll(hold.isEmpty() ? map.on(name, Kind.PRESS) : hold);
				} else if (!b.down && b.time >= AGAIN) {
					if (b.open) on.addAll(map.on(name, Kind.PRESS)); // there was no second tap
					b.open = b.tapped = false;
				}
			}
			on.addAll(b.does);
		});
		all.values().removeIf(b -> !b.down && !b.open && !b.tapped);
		return on;
	}

	private void down(String name, Button b, PadMap map) {
		List<PadAction> twice = live(map, name, Kind.DOUBLE), press = map.on(name, Kind.PRESS);
		if (b.tapped && !twice.isEmpty()) {
			b.tapped = b.open = false;
			b.does.addAll(twice);
			return;
		}
		b.tapped = false;
		b.open = !live(map, name, Kind.HOLD).isEmpty() || !goesOn(twice, press);
		if (!b.open) b.does.addAll(press);
	}

	private void up(String name, Button b, PadMap map, Set<PadAction> on) {
		boolean tap = b.open || !b.does.isEmpty() && b.time < HOLD;
		List<PadAction> twice = live(map, name, Kind.DOUBLE), press = map.on(name, Kind.PRESS);
		// After a double tap the next one begins anew.
		boolean second = b.does.stream().anyMatch(a -> map.kind(a) == Kind.DOUBLE);
		b.does.clear();
		b.tapped = tap && !second && !twice.isEmpty();
		if (!b.open || b.tapped && !goesOn(twice, press)) return;
		b.open = false;
		on.addAll(press);
	}

	private List<PadAction> live(PadMap map, String input, Kind kind) { return map.on(input, kind).stream().filter(live).toList(); }

	/** Whether the double tap follows from the press, so that the press need not wait. */
	private static boolean goesOn(List<PadAction> twice, List<PadAction> press) {
		for (PadAction a : twice) if (a.with() == null || !press.contains(a.with())) return false;
		return true;
	}

	/** How fast a held direction repeats, from 1 to 5. 3 is the usual speed. */
	public void speed(int level) {
		slower = new float[] {1.8f, 1.35f, 1, 0.75f, 0.55f}[Math.max(1, Math.min(5, level)) - 1];
		if (buttons != null) buttons.speed(level);
	}

	/** {@code inputs}: how far each input is pushed, from 0 to 1. What is missing is at rest. */
	public void update(Map<String, Float> inputs, PadMap map, float seconds) {
		if (buttons != null) {
			Map<String, Float> some = inputs;
			if (!inputs.isEmpty()) {
				some = new HashMap<>(inputs);
				some.keySet().removeIf(i -> i.startsWith("a"));
			}
			buttons.update(some, map, seconds);
		}
		// The other one is only for directions.
		Set<PadAction> on = buttons == null ? Set.of() : buttons(inputs, map, seconds);
		pressed.clear();
		released.clear();
		repeats.clear();
		for (PadAction a : ALL) {
			float v = a.direct() ? map.pushed(a, inputs) : on.contains(a) ? 1 : 0;
			values[a.ordinal()] = v;
			boolean was = down.contains(a), is = v >= (was ? UP : DOWN);
			if (is && !was) {
				down.add(a);
				pressed.add(a);
				repeats.add(a);
				wait.put(a, FIRST * slower);
			} else if (!is && was) {
				down.remove(a);
				released.add(a);
			} else if (is) {
				float left = wait.get(a) - seconds;
				if (left <= 0) {
					repeats.add(a);
					left = NEXT * slower;
				}
				wait.put(a, left);
			}
		}
	}

	public float value(PadAction a) { return values[a.ordinal()]; }
	public boolean pressed(PadAction a) { return pressed.contains(a); }
	public boolean released(PadAction a) { return released.contains(a); }
	public boolean held(PadAction a) { return down.contains(a); }
	/** Went down, or has been held long enough to count again. */
	public boolean repeats(PadAction a) { return repeats.contains(a); }

	/** What only the buttons say, the D-pad among them. */
	public PadReader buttons() { return buttons == null ? this : buttons; }
	/** Like {@link #axis}, without the buttons. */
	public float stick(PadAction less, PadAction more) { return buttons().axis(less, more) != 0 ? 0 : axis(less, more); }

	/** -1 to 1 along one direction. */
	public float axis(PadAction less, PadAction more) { return value(more) - value(less); }
	/** -1, 0 or 1 when a menu should move. */
	public int step(PadAction less, PadAction more) { return (repeats(more) ? 1 : 0) - (repeats(less) ? 1 : 0); }
}
