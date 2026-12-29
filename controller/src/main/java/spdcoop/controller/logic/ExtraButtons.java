package spdcoop.controller.logic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Buttons that a controller SDL knows has besides those SDL has a name for, such as some on the back. They go by number,
 * from {@link #FIRST} on, so nobody has to know the controller for them to work.
 */
public final class ExtraButtons {
	/** Added to the number, so that it is none of SDL's own. */
	public static final int FIRST = 100;
	/** Many controllers report a trigger as a button too, which is down as soon as the trigger is this far. */
	private static final float TRIGGER = 0.1f;
	private static final Pattern NAMED = Pattern.compile("(?<!,crc):b(\\d{1,3})(?=,|$)");

	private final List<Integer> extra = new ArrayList<>();
	/** Those that are down now, and those of them that went down with a trigger and mean nothing. */
	private final Set<Integer> down = new HashSet<>(), echoes = new HashSet<>();

	/** @param mapping how SDL reads the controller, or null; @param count how many buttons it has */
	public ExtraButtons(String mapping, int count) {
		if (mapping == null) return;
		Set<Integer> named = new HashSet<>();
		for (Matcher m = NAMED.matcher(mapping); m.find(); ) named.add(Integer.parseInt(m.group(1)));
		for (int b = 0; b < Math.min(count, 256); b++) if (!named.contains(b)) extra.add(b);
	}

	/** Their numbers on the controller itself. */
	public List<Integer> all() { return extra; }

	/** Adds those that are pressed to what SDL has read already. */
	public void read(IntPredicate pressed, Map<String, Float> inputs) {
		boolean trigger = inputs.getOrDefault("a4+", 0f) > TRIGGER || inputs.getOrDefault("a5+", 0f) > TRIGGER;
		for (int b : extra) {
			if (!pressed.test(b)) {
				down.remove(b);
				echoes.remove(b);
				continue;
			}
			if (down.add(b) && trigger) echoes.add(b);
			if (!echoes.contains(b)) inputs.put("b" + (FIRST + b), 1f);
		}
	}
}
