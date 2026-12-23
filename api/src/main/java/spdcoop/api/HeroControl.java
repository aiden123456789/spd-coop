package spdcoop.api;

/**
 * The only way player input reaches the rules. Mouse, touch and controller all call this.
 * Solo play acts on it directly; multiplayer turns each call into a message.
 */
public interface HeroControl {
	/** Walks one step per call; each value is -1, 0 or 1. */
	void move(int dx, int dy);

	/** Attack pressed or released. Held means keep swinging, where the mode allows it. */
	void attack(boolean pressed);

	/** Picks an enemy by actor id, or -1 to clear it. */
	void target(int actorId);

	/** Uses the item that heals the hero best. */
	void heal();

	void attackMode(AttackMode mode);

	AttackMode attackMode();

	/** True while the real-time clock runs (on a floor, with real time switched on). */
	boolean realTime();

	/** Whether the Wait button does anything now. */
	default boolean canWait() { return true; }
}
