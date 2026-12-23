package spdcoop.soundtrack;

/**
 * Follows one floor's boss from what a window can see, so that it works the same alone and in a
 * network game, where the rules run elsewhere. Bosses may be missing before their fight (most arrive
 * when it starts) and in the middle of it (Tengu), so a missing boss is not a dead one while the floor
 * is still sealed.
 */
final class BossWatch {
	enum Boss { NONE, WAITING, SEEN }

	private Object floor;
	private boolean seen, over;

	/**
	 * @param floor      the floor itself; another object means another visit
	 * @param bossFloor  whether this floor has a boss at all
	 * @param beaten     whether its boss was dead already, looked at only when the floor is new
	 * @param sealed     whether the fight's doors are shut
	 * @param here       whether a living boss is on the floor
	 * @param inSight    whether the hero sees one
	 */
	Boss look(Object floor, boolean bossFloor, boolean beaten, boolean sealed, boolean here, boolean inSight) {
		if (floor != this.floor) {
			this.floor = floor;
			seen = false;
			over = beaten;
		}
		if (!bossFloor || over) return Boss.NONE;
		if (inSight) seen = true;
		if (seen && !sealed && !here) {
			over = true;
			return Boss.NONE;
		}
		return seen ? Boss.SEEN : Boss.WAITING;
	}

	void forget() { floor = null; }
}
