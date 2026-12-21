package spdcoop.controller;

import com.watabou.utils.GameSettings;

/** Controller choices, stored with the game's own settings. */
public final class PadSettings {
	private static final String DEAD_ZONE = "spdcoop_pad_dead_zone";
	private static final String VIBRATION = "spdcoop_pad_vibration";

	private PadSettings() {}

	/** Stick dead zone in hundredths (default 25 = 0.25). */
	public static float deadZone() { return GameSettings.getInt(DEAD_ZONE, 25, 0, 90) / 100f; }
	public static void deadZone(int hundredths) { GameSettings.put(DEAD_ZONE, hundredths); }

	public static boolean vibration() { return GameSettings.getBoolean(VIBRATION, true); }
	public static void vibration(boolean on) { GameSettings.put(VIBRATION, on); }
}
