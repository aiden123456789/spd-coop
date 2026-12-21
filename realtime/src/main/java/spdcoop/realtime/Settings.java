package spdcoop.realtime;

import com.watabou.utils.GameSettings;
import spdcoop.api.AttackMode;
import spdcoop.api.Difficulty;

/** Player choices for real-time play, stored with the game's own settings. */
public final class Settings {
	private static final String REAL_TIME = "spdcoop_real_time";
	private static final String ATTACK_MODE = "spdcoop_attack_mode";
	private static final String DIFFICULTY = "spdcoop_difficulty";
	private static final String PAUSE_IN_MENUS = "spdcoop_pause_in_menus";

	private Settings() {}

	public static boolean realTime() { return GameSettings.getBoolean(REAL_TIME, true); }
	public static void realTime(boolean on) { GameSettings.put(REAL_TIME, on); }

	/** Auto by default. */
	public static AttackMode attackMode() {
		try {
			return AttackMode.valueOf(GameSettings.getString(ATTACK_MODE, AttackMode.AUTO.name()));
		} catch (IllegalArgumentException e) {
			return AttackMode.AUTO;
		}
	}

	public static void attackMode(AttackMode mode) { GameSettings.put(ATTACK_MODE, mode.name()); }

	public static AttackMode nextAttackMode() {
		AttackMode next = AttackMode.values()[(attackMode().ordinal() + 1) % AttackMode.values().length];
		attackMode(next);
		return next;
	}

	/** Normal by default. */
	public static Difficulty difficulty() {
		try {
			return Difficulty.valueOf(GameSettings.getString(DIFFICULTY, Difficulty.NORMAL.name()));
		} catch (IllegalArgumentException e) {
			return Difficulty.NORMAL;
		}
	}

	public static void difficulty(Difficulty d) { GameSettings.put(DIFFICULTY, d.name()); }

	/** Solo only: stop the clock while a window such as the bag is open. */
	public static boolean pauseInMenus() { return GameSettings.getBoolean(PAUSE_IN_MENUS, true); }
	public static void pauseInMenus(boolean on) { GameSettings.put(PAUSE_IN_MENUS, on); }
}
