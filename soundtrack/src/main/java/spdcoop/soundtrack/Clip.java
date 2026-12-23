package spdcoop.soundtrack;

import java.util.List;

/**
 * The recordings. Their files are already levelled: the loudest moment of each is equally loud, except
 * {@link #KEEP_LOWER}, which is 8 dB below the rest. No volume needs to be corrected in the code.
 */
enum Clip {
	SILENT("silent_ambience", 8.87f),
	MENU("menu_ambience", 34.95f),
	KEEP_LOWER("keep_lower", 46.9f),
	RATTLING("rattling", 8.32f),
	MINECRAFT_END("minecraft_end", 30.34f),
	BROKEN_PIANO("broken_piano", 12.25f),
	HOLLOW_SCREAMS("hollow_screams", 13.91f),
	BUILD_UP("boss_build_up", 31.75f),
	BOSS("boss_music", 103.33f);

	/** What comes and goes over the silent ambience in the dungeon. */
	static final List<Clip> OVERLAYS = List.of(MENU, KEEP_LOWER, RATTLING, MINECRAFT_END, BROKEN_PIANO, HOLLOW_SCREAMS);

	final String file;
	final float seconds;

	Clip(String name, float seconds) {
		this.file = name + ".ogg";
		this.seconds = seconds;
	}
}
