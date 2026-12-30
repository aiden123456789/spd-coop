package spdcoop.soundtrack;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The recordings. Their files are already levelled, so no volume needs to be corrected in the code: the
 * loudest moment of each is equally loud, except for a few that are meant to stay in the background
 * ({@code keep_lower}, {@code bass_sounds_two, _three, _four, _six}, {@code bass_slide} and {@code scratchy}: 11 to 12 dB below).
 * {@code same_note} is 1 dB below, or it would clip.
 */
enum Clip {
	SILENT("silent_ambience", 8.87f),
	MENU("menu_ambience", 34.94f, 3),
	KEEP_LOWER("keep_lower", 46.89f, 3),
	RATTLING("rattling", 8.32f, 3),
	MINECRAFT_END("minecraft_end", 30.33f, 3),
	BROKEN_PIANO("broken_piano", 6.54f, 3),
	HOLLOW_SCREAMS("hollow_screams", 13.9f, 3),
	BASS_SOUNDS("bass_sounds", 26.53f, 3),
	BASS_SOUNDS_2("bass_sounds_two", 21.07f, 3),
	BASS_SOUNDS_3("bass_sounds_three", 10.83f, 3),
	BASS_SOUNDS_4("bass_sounds_four", 20.48f, 3),
	BASS_SOUNDS_6("bass_sounds_six", 29.31f, 3),
	BASS_SOUNDS_7("bass_sounds_seven", 16.81f, 3),
	BASS_SOUNDS_8("bass_sounds_eight", 17.96f, 3),
	BASS_SLIDE("bass_slide", 17.62f, 3),
	SCRATCHY("scratchy", 9.64f, 3),
	NAPKINS("napkins", 16f, 3),
	PIANO("piano", 6.95f, 3),
	DARK_BELLS("dark_bells", 7.16f, 3),
	SAME_NOTE("same_note", 23.5f, 3),
	CANT_PLAY_PIANO("cant_play_piano", 15.48f, 3),
	PLAYING_WITH_MY_FOOT("playing_with_my_foot", 8.02f, 3),
	CHORD("chord", 7.81f, 3),
	CHORDS("chords", 31.09f, 3),
	/** Slowed, damaged bits of the boss's music. There is no clean take of them, nor should there be. */
	BOSS_PIECE_1("boss_piece_one", 6f),
	BOSS_PIECE_2("boss_piece_two", 6f),
	BOSS_PIECE_3("boss_piece_three", 6f),
	BOSS_PIECE_4("boss_piece_four", 6f),
	BOSS_PIECE_5("boss_piece_five", 6f),
	BOSS_PIECE_6("boss_piece_six", 6f),
	/** The same of the other bosses' music, and of the songs of the last two floors. */
	BOSS_2_PIECE_1("boss_two_piece_one", 6f),
	BOSS_2_PIECE_2("boss_two_piece_two", 6f),
	BOSS_2_PIECE_3("boss_two_piece_three", 6f),
	BOSS_2_PIECE_4("boss_two_piece_four", 6f),
	BOSS_2_PIECE_5("boss_two_piece_five", 6f),
	BOSS_2_PIECE_6("boss_two_piece_six", 6f),
	BOSS_3_PIECE_1("boss_three_piece_one", 6f),
	BOSS_3_PIECE_2("boss_three_piece_two", 6f),
	BOSS_3_PIECE_3("boss_three_piece_three", 6f),
	BOSS_3_PIECE_4("boss_three_piece_four", 6f),
	BOSS_3_PIECE_5("boss_three_piece_five", 6f),
	BOSS_3_PIECE_6("boss_three_piece_six", 6f),
	BOSS_4_PIECE_1("boss_four_piece_one", 6f),
	BOSS_4_PIECE_2("boss_four_piece_two", 6f),
	BOSS_4_PIECE_3("boss_four_piece_three", 6f),
	BOSS_4_PIECE_4("boss_four_piece_four", 6f),
	BOSS_4_PIECE_5("boss_four_piece_five", 6f),
	BOSS_4_PIECE_6("boss_four_piece_six", 6f),
	BOSS_5_PIECE_1("boss_five_piece_one", 6f),
	BOSS_5_PIECE_2("boss_five_piece_two", 6f),
	BOSS_5_PIECE_3("boss_five_piece_three", 6f),
	BOSS_5_PIECE_4("boss_five_piece_four", 6f),
	BOSS_5_PIECE_5("boss_five_piece_five", 6f),
	BOSS_5_PIECE_6("boss_five_piece_six", 6f),
	AFTER_BOSS_PIECE_1("after_boss_piece_one", 6f),
	AFTER_BOSS_PIECE_2("after_boss_piece_two", 6f),
	AFTER_BOSS_PIECE_3("after_boss_piece_three", 6f),
	AFTER_BOSS_PIECE_4("after_boss_piece_four", 6f),
	AFTER_BOSS_PIECE_5("after_boss_piece_five", 6f),
	AFTER_BOSS_PIECE_6("after_boss_piece_six", 6f),
	LAST_FLOOR_PIECE_1("last_floor_piece_one", 6f),
	LAST_FLOOR_PIECE_2("last_floor_piece_two", 6f),
	LAST_FLOOR_PIECE_3("last_floor_piece_three", 6f),
	LAST_FLOOR_PIECE_4("last_floor_piece_four", 6f),
	LAST_FLOOR_PIECE_5("last_floor_piece_five", 6f),
	LAST_FLOOR_PIECE_6("last_floor_piece_six", 6f),
	BUILD_UP("boss_build_up", 31.75f),
	BOSS("boss_music", 103.33f),
	BOSS_2("boss_music_two", 49.33f),
	BOSS_3("boss_music_three", 118.72f),
	BOSS_4("boss_music_four", 200.3f),
	BOSS_5("boss_music_five", 81.81f),
	/** For a fight with a shopkeeper. Eight bars of 2.9 s and a break of two with only a few soft hits. Only drums, so it has louder peaks than the bosses' and is quieter on average. */
	SHOPKEEPER("shopkeeper_beat", 29f),
	/** For the floor of the last boss once they are dead, and for the one below. They stay in the background: -28 LUFS, about half as loud as a boss's. */
	AFTER_FINAL_BOSS("after_final_boss", 48.2f),
	LAST_FLOOR("last_floor_piano", 153.71f),
	GRASS("grass", 10.45f);

	/** What comes and goes over the silent ambience in the dungeon. */
	static final List<Clip> OVERLAYS = List.of(MENU, KEEP_LOWER, RATTLING, MINECRAFT_END, BROKEN_PIANO, HOLLOW_SCREAMS,
			BASS_SOUNDS, BASS_SOUNDS_2, BASS_SOUNDS_3, BASS_SOUNDS_4, BASS_SOUNDS_6, BASS_SOUNDS_7, BASS_SOUNDS_8, BASS_SLIDE,
			SCRATCHY, NAPKINS, PIANO, DARK_BELLS, SAME_NOTE, CANT_PLAY_PIANO, PLAYING_WITH_MY_FOOT, CHORD, CHORDS,
			BOSS_PIECE_1, BOSS_PIECE_2, BOSS_PIECE_3, BOSS_PIECE_4, BOSS_PIECE_5, BOSS_PIECE_6,
			BOSS_2_PIECE_1, BOSS_2_PIECE_2, BOSS_2_PIECE_3, BOSS_2_PIECE_4, BOSS_2_PIECE_5, BOSS_2_PIECE_6,
			BOSS_3_PIECE_1, BOSS_3_PIECE_2, BOSS_3_PIECE_3, BOSS_3_PIECE_4, BOSS_3_PIECE_5, BOSS_3_PIECE_6,
			BOSS_4_PIECE_1, BOSS_4_PIECE_2, BOSS_4_PIECE_3, BOSS_4_PIECE_4, BOSS_4_PIECE_5, BOSS_4_PIECE_6,
			BOSS_5_PIECE_1, BOSS_5_PIECE_2, BOSS_5_PIECE_3, BOSS_5_PIECE_4, BOSS_5_PIECE_5, BOSS_5_PIECE_6,
			AFTER_BOSS_PIECE_1, AFTER_BOSS_PIECE_2, AFTER_BOSS_PIECE_3, AFTER_BOSS_PIECE_4, AFTER_BOSS_PIECE_5, AFTER_BOSS_PIECE_6,
			LAST_FLOOR_PIECE_1, LAST_FLOOR_PIECE_2, LAST_FLOOR_PIECE_3, LAST_FLOOR_PIECE_4, LAST_FLOOR_PIECE_5, LAST_FLOOR_PIECE_6);

	/** Every boss has their own. All sound equally loud: about -18.5 LUFS. */
	static Clip boss(int depth) {
		return switch (depth) {
			case 5 -> BOSS_2; // Goo
			case 10 -> BOSS_4; // Tengu
			case 20 -> BOSS_5; // the Dwarf King
			case 25 -> BOSS_3; // Yog-Dzewa
			default -> BOSS; // DM-300, on floor 15
		};
	}

	/** What a floor without a living boss has all the time, or null: most have only what comes and goes. */
	static Clip song(int depth) { return depth == 25 ? AFTER_FINAL_BOSS : depth == 26 ? LAST_FLOOR : null; }

	/** These are only ever heard damaged, so there is no file of their clean take. */
	private static final Set<Clip> NEVER_CLEAN = EnumSet.of(PIANO, DARK_BELLS, SAME_NOTE,
			CANT_PLAY_PIANO, PLAYING_WITH_MY_FOOT);

	private static final String[] TAKES = {"", "_corrupt_one", "_corrupt_two", "_corrupt_three"};

	private final String name;
	final float seconds;
	/** How many damaged takes there are besides the clean one, all of the same length. */
	final int corrupted;

	Clip(String name, float seconds) { this(name, seconds, 0); }

	Clip(String name, float seconds, int corrupted) {
		this.name = name;
		this.seconds = seconds;
		this.corrupted = corrupted;
	}

	boolean neverClean() { return NEVER_CLEAN.contains(this); }

	/** Take 0 is the clean one. */
	String file(int take) { return name + TAKES[take] + ".ogg"; }

	/** Which of the player's three volumes it goes by, and which of the three switches it belongs to. */
	enum Kind { SOUND, AMBIENCE, MUSIC }

	Kind kind() { return this == GRASS ? Kind.SOUND : this == SILENT ? Kind.AMBIENCE : Kind.MUSIC; }
}
