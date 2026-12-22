package spdcoop.realtime.logic;

/**
 * One hero's chance at a surprise attack on one enemy. The original gives a turn to take it, which
 * in real time is over in an instant. Here it stays open until one of the two moves, or the hero
 * strikes. Positions are map cells.
 */
public final class Ambush {
	private boolean open, spent;
	private int enemyAt = -1, heroAt = -1;

	/** Called every step. {@code unaware} is the original's own answer to whether the enemy would be surprised now. */
	public void watch(int enemy, int hero, boolean unaware) {
		boolean moved = enemy != enemyAt || hero != heroAt;
		if (moved) open = spent = false;
		if (!unaware) spent = false; // it noticed; the next time it loses track is a new chance
		else if (!spent) open = true;
		enemyAt = enemy;
		heroAt = hero;
	}

	public boolean open(int enemy, int hero) { return open && enemy == enemyAt && hero == heroAt; }

	/** The hero struck, hit or miss. */
	public void strike() {
		open = false;
		spent = true;
	}
}
