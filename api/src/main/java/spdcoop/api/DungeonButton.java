package spdcoop.api;

/** Marks a button of the menus that takes the player into the dungeon at once. It has a sound of its own. */
public interface DungeonButton {
	/** Some buttons do so only at times. */
	default boolean enters() { return true; }
}
