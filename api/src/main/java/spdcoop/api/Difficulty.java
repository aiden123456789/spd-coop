package spdcoop.api;

/** How fast enemies are in real time. The seconds are in balance.json under enemy.attack. */
public enum Difficulty {
	/** Always at full speed. The hero outruns enemies, and gets three swings to each of their attacks. */
	EASY("easy"),
	/** One for one, as in the original, with or without slowing down in a fight. */
	NORMAL("normal");

	final String key;

	Difficulty(String key) { this.key = key; }
}
