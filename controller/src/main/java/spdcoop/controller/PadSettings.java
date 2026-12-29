package spdcoop.controller;

import com.watabou.utils.GameSettings;

/** Controller choices, stored with the game's own settings. */
public final class PadSettings {
	private static final String DEAD_ZONE = "spdcoop_pad_dead_zone";
	private static final String VIBRATION = "spdcoop_pad_vibration";
	private static final String GLYPHS = "spdcoop_pad_glyphs";
	/** The first is from when there was only the D-pad to choose. */
	private static final String DPAD_ONLY = "spdcoop_pad_dpad_inventory", INVENTORY = "spdcoop_pad_inventory_movement";
	private static final String STICKY = "spdcoop_pad_sticky_cursor";

	private PadSettings() {}

	/** Stick dead zone in hundredths (default 35 = 0.35). */
	public static float deadZone() { return GameSettings.getInt(DEAD_ZONE, 35, 0, 90) / 100f; }
	public static void deadZone(int hundredths) { GameSettings.put(DEAD_ZONE, hundredths); }

	public static boolean vibration() { return GameSettings.getBoolean(VIBRATION, true); }
	public static void vibration(boolean on) { GameSettings.put(VIBRATION, on); }

	/** The row of buttons along the bottom of the dungeon. */
	public static boolean glyphs() { return GameSettings.getBoolean(GLYPHS, true); }
	public static void glyphs(boolean on) { GameSettings.put(GLYPHS, on); }

	/** What moves through the inventory. With one of the two, the other one walks while it is open. */
	public enum Movement {
		BOTH("Off"), DPAD("D-Pad"), STICK("Left Stick");

		public final String label;
		Movement(String label) { this.label = label; }
	}

	public static Movement inventory() {
		Movement old = GameSettings.getBoolean(DPAD_ONLY, false) ? Movement.DPAD : Movement.BOTH;
		try {
			return Movement.valueOf(GameSettings.getString(INVENTORY, old.name()));
		} catch (IllegalArgumentException e) {
			return old;
		}
	}

	public static void inventory(Movement m) { GameSettings.put(INVENTORY, m.name()); }

	/** The cursor goes slower over an enemy while something is aimed. */
	public static boolean sticky() { return GameSettings.getBoolean(STICKY, true); }
	public static void sticky(boolean on) { GameSettings.put(STICKY, on); }
}
