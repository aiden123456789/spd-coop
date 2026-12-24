package spdcoop.controller.logic;

/** Tells a mouse that somebody uses from one that was only bumped while they play with a controller. */
public final class MouseMoves {
	/** How far it has to go in how many seconds, and how long after the controller was used it does not count. */
	private static final float FAR = 12, WITHIN = 0.5f, AFTER = 0.3f;

	private float x, y, gone, time, sincePad = AFTER;
	private boolean known;

	/** The controller is being used now. */
	public void pad() {
		sincePad = 0;
		lost();
	}

	/** The game itself puts the mouse elsewhere, so where it was means nothing any more. */
	public void lost() { known = false; }

	/** Called every frame. */
	public void frame(float seconds) {
		sincePad += seconds;
		if ((time += seconds) < WITHIN) return;
		time = gone = 0;
	}

	/** The mouse is here now. True if it was meant. */
	public boolean meant(float toX, float toY) {
		if (sincePad < AFTER) return false;
		if (!known) time = gone = 0; // where it is means nothing yet, only where it goes
		else gone += Math.abs(toX - x) + Math.abs(toY - y);
		known = true;
		x = toX;
		y = toY;
		return gone >= FAR;
	}
}
