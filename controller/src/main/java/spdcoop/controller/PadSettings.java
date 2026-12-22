package spdcoop.controller;

import com.watabou.utils.GameSettings;

/** Controller choices, stored with the game's own settings. */
public final class PadSettings {
	private static final String DEAD_ZONE = "spdcoop_pad_dead_zone";
	private static final String VIBRATION = "spdcoop_pad_vibration";
	private static final String GLYPHS = "spdcoop_pad_glyphs";
	private static final String WHEEL = "spdcoop_wheel";

	private PadSettings() {}

	/** Stick dead zone in hundredths (default 35 = 0.35). */
	public static float deadZone() { return GameSettings.getInt(DEAD_ZONE, 35, 0, 90) / 100f; }
	public static void deadZone(int hundredths) { GameSettings.put(DEAD_ZONE, hundredths); }

	public static boolean vibration() { return GameSettings.getBoolean(VIBRATION, true); }
	public static void vibration(boolean on) { GameSettings.put(VIBRATION, on); }

	/** The row of buttons along the bottom of the dungeon. */
	public static boolean glyphs() { return GameSettings.getBoolean(GLYPHS, true); }
	public static void glyphs(boolean on) { GameSettings.put(GLYPHS, on); }

	/** One button for a wheel of the quick items, and not the row of six. */
	public static boolean wheel() { return GameSettings.getBoolean(WHEEL, false); }
	public static void wheel(boolean on) { GameSettings.put(WHEEL, on); }
}
