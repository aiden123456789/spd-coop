package spdcoop.api;

import java.util.Arrays;

/** How fast enemies are in real time. The seconds are in balance.json under enemy.attack. */
public enum Difficulty {
	/** Always at full speed. The hero outruns enemies, and gets three swings to each of their attacks. */
	EASY("easy", "Easy"),
	/** One for one, as in the original, with or without slowing down in a fight. */
	NORMAL("normal", "Normal");

	final String key;
	public final String label;

	Difficulty(String key, String label) {
		this.key = key;
		this.label = label;
	}

	/** What to call them, in order. */
	public static String[] labels() { return Arrays.stream(values()).map(d -> d.label).toArray(String[]::new); }
}
