package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.watabou.utils.GameSettings;
import spdcoop.api.AttackMode;
import spdcoop.api.Difficulty;

/** Player choices for real-time play, stored with the game's own settings. */
public final class Settings {
	private static final String REAL_TIME = "spdcoop_real_time";
	private static final String ATTACK_MODE = "spdcoop_attack_mode";
	private static final String DIFFICULTY = "spdcoop_difficulty";
	private static final String SLOW_COMBAT = "spdcoop_slow_combat";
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

	/** This saved game's difficulty. A game from before the choice existed uses the last one picked. */
	public static Difficulty difficulty() {
		return read(DIFFICULTY + "_" + GamesInProgress.curSlot, chosenDifficulty());
	}

	/** Changes the current game, and what the next new game starts with. */
	public static void difficulty(Difficulty d) {
		chooseDifficulty(d);
		newGame();
	}

	/** What the next new game starts with. Normal by default. */
	public static Difficulty chosenDifficulty() { return read(DIFFICULTY, Difficulty.NORMAL); }
	public static void chooseDifficulty(Difficulty d) { GameSettings.put(DIFFICULTY, d.name()); }

	/** Whether this saved game slows down to turns in a fight. Easy never does: it is quick all the time. */
	public static boolean slowCombat() { return difficulty() == Difficulty.NORMAL && pickedSlowCombat(); }

	/** Whether a turn is as short as one of the hero's quick steps, for everyone and everything: Normal without slow combat. */
	public static boolean stepForStep() { return difficulty() == Difficulty.NORMAL && !pickedSlowCombat(); }

	private static boolean pickedSlowCombat() { return GameSettings.getBoolean(SLOW_COMBAT + "_" + GamesInProgress.curSlot, chosenSlowCombat()); }

	/** What the next new game on Normal starts with. On by default. */
	public static boolean chosenSlowCombat() { return GameSettings.getBoolean(SLOW_COMBAT, true); }
	public static void chooseSlowCombat(boolean on) { GameSettings.put(SLOW_COMBAT, on); }

	/** A new game begins in the current slot: it keeps what was picked for it. */
	public static void newGame() {
		GameSettings.put(DIFFICULTY + "_" + GamesInProgress.curSlot, chosenDifficulty().name());
		GameSettings.put(SLOW_COMBAT + "_" + GamesInProgress.curSlot, chosenSlowCombat());
	}

	private static Difficulty read(String key, Difficulty otherwise) {
		try {
			return Difficulty.valueOf(GameSettings.getString(key, otherwise.name()));
		} catch (IllegalArgumentException e) {
			return otherwise;
		}
	}

	/** Solo only: stop the clock while a window such as the bag is open. */
	public static boolean pauseInMenus() { return GameSettings.getBoolean(PAUSE_IN_MENUS, true); }
	public static void pauseInMenus(boolean on) { GameSettings.put(PAUSE_IN_MENUS, on); }
}
