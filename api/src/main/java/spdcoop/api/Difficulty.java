package spdcoop.api;

import java.util.Arrays;

/** How fast enemies are in real time, and what happens when everyone falls. The seconds are in balance.json under enemy.attack. */
public enum Difficulty {
	/** Always at full speed. The hero outruns enemies, and gets three swings to each of their attacks. */
	EASY("easy", "Easy"),
	/** One for one, as in the original, with or without slowing down in a fight. */
	NORMAL("normal", "Normal"),
	/** As fast as Normal. In a network game nobody has extra lives: friends can help each other up, and when everyone has fallen the run is over. */
	HARDCORE("normal", "Hardcore");

	final String key;
	public final String label;

	Difficulty(String key, String label) {
		this.key = key;
		this.label = label;
	}

	/** What to call the first {@code count} of them, in order. */
	public static String[] labels(int count) { return Arrays.stream(values()).limit(count).map(d -> d.label).toArray(String[]::new); }
}
