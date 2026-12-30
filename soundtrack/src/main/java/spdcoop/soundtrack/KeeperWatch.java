package spdcoop.soundtrack;

/**
 * Whether there is a fight with a shopkeeper to be heard: from when the hero first sees him angry until he is dead or the
 * hero is gone. Whoever hides from him for a while hears the dungeon again.
 */
final class KeeperWatch {
	/** Seconds without seeing him after which it is quiet. */
	static final float HIDDEN = 12;

	private Object floor;
	private float left;

	/**
	 * @param floor   the floor itself; another object means another visit
	 * @param here    whether an angry one is on it, alive
	 * @param inSight whether the hero sees him
	 */
	boolean look(float dt, Object floor, boolean here, boolean inSight) {
		if (floor != this.floor || !here) left = 0;
		this.floor = floor;
		if (here && inSight) left = HIDDEN;
		else left = Math.max(0, left - dt);
		return left > 0;
	}

	void forget() {
		floor = null;
		left = 0;
	}
}
