package spdcoop.controller.logic;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** The buttons that do nothing else in the dungeon: which are down, and which have just gone down. */
public final class FreeButtons {
	private final Set<String> down = new HashSet<>(), pressed = new TreeSet<>();

	/** Called every frame. {@code inputs}: how far each input is pushed, from 0 to 1. */
	public void update(Map<String, Float> inputs, PadMap map) {
		pressed.clear();
		down.removeIf(in -> inputs.getOrDefault(in, 0f) < PadReader.UP);
		inputs.forEach((in, v) -> { if (v >= PadReader.DOWN && down.add(in)) pressed.add(in); });
		pressed.removeIf(in -> !map.free(in));
	}

	/** In the same order every time. */
	public Set<String> pressed() { return pressed; }
	public boolean held(String input) { return down.contains(input); }
}
