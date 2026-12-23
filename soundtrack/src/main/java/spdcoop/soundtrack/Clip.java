package spdcoop.soundtrack;

import java.util.List;

/**
 * The recordings. Their files are already levelled: the loudest moment of each is equally loud, except
 * {@link #KEEP_LOWER}, which is 11 dB below the rest, and {@link #BASS_SOUNDS} to {@link #NAPKINS}, which are
 * 12 dB below. No volume needs to be corrected in the code.
 */
enum Clip {
	SILENT("silent_ambience", 8.87f),
	MENU("menu_ambience", 34.95f),
	KEEP_LOWER("keep_lower", 46.9f),
	RATTLING("rattling", 8.32f),
	MINECRAFT_END("minecraft_end", 30.34f),
	BROKEN_PIANO("broken_piano", 12.25f),
	HOLLOW_SCREAMS("hollow_screams", 13.91f),
	BASS_SOUNDS("bass_sounds", 26.54f),
	BASS_SOUNDS_2("bass_sounds_two", 21.08f),
	BASS_SOUNDS_3("bass_sounds_three", 10.84f),
	BASS_SOUNDS_4("bass_sounds_four", 20.48f),
	BASS_SOUNDS_5("bass_sounds_five", 33.46f),
	BASS_SOUNDS_6("bass_sounds_six", 29.32f),
	BASS_SOUNDS_7("bass_sounds_seven", 16.82f),
	BASS_SOUNDS_8("bass_sounds_eight", 17.97f),
	BASS_SLIDE("bass_slide", 17.63f),
	SCRATCHY("scratchy", 9.65f),
	CUP_OF_ICE("cup_of_ice", 8.92f),
	CUP_OF_ICE_2("cup_of_ice_two", 16.22f),
	SCOOTCHING("scootching", 12.85f),
	STOMPING("stomping", 11.23f),
	NAPKINS("napkins", 16f),
	BUILD_UP("boss_build_up", 31.75f),
	BOSS("boss_music", 103.33f);

	/** What comes and goes over the silent ambience in the dungeon. */
	static final List<Clip> OVERLAYS = List.of(MENU, KEEP_LOWER, RATTLING, MINECRAFT_END, BROKEN_PIANO, HOLLOW_SCREAMS,
			BASS_SOUNDS, BASS_SOUNDS_2, BASS_SOUNDS_3, BASS_SOUNDS_4, BASS_SOUNDS_5, BASS_SOUNDS_6, BASS_SOUNDS_7, BASS_SOUNDS_8,
			BASS_SLIDE, SCRATCHY, CUP_OF_ICE, CUP_OF_ICE_2, SCOOTCHING, STOMPING, NAPKINS);

	final String file;
	final float seconds;

	Clip(String name, float seconds) {
		this.file = name + ".ogg";
		this.seconds = seconds;
	}
}
