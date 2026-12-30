package spdcoop.api;

/**
 * Reads and writes the player's choice between the original turn-based rules and real-time
 * combat. The real-time mod installs one; settings UIs check {@link RealTimeToggles#get()} so
 * the option stays hidden when real time is not installed.
 */
public interface RealTimeToggle {
	boolean realTime();

	void setRealTime(boolean on);

	/** Applies to real time only; the original's turns are always one for one. */
	Difficulty difficulty();

	void setDifficulty(Difficulty d);

	/** Whether the run on the screen has extra lives. That is settled when it begins. */
	boolean extraLives();

	/** The same for the next new run. */
	boolean nextExtraLives();

	void setNextExtraLives(boolean on);

	/** The turns of a fight show as a circle over the hero instead of a bar. */
	boolean turnCircle();

	void setTurnCircle(boolean on);

	/** How solid the bar or circle is, from 10 to 100 percent. */
	int timerOpacity();

	void setTimerOpacity(int percent);

	/** How everyone's moves in a fight show. */
	TurnView turnView();

	void setTurnView(TurnView v);

	/** The tile the hero walks to, or attacks somebody on, is marked. */
	boolean targetTile();

	void setTargetTile(boolean on);

	/** Playing alone: time stands still while a window such as the bag is open. */
	boolean pauseInMenus();

	void setPauseInMenus(boolean on);
}