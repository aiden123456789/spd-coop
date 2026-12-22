package spdcoop.api;

/** How fast enemies attack in real time. The seconds are in balance.json under enemy.attack. */
public enum Difficulty {
	/** Three hero swings to each enemy attack. */
	EASY("easy"),
	/** One for one, as in the original. */
	NORMAL("normal");

	final String key;

	Difficulty(String key) { this.key = key; }
}
