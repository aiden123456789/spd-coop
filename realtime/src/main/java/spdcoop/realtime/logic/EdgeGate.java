package spdcoop.realtime.logic;

/**
 * Whether a hero who walks at a chasm means it. Steps at the edge count as tries: a held key makes one
 * after another, a tap or click just one. All times are in seconds.
 */
public final class EdgeGate {
	/** Tries closer together than this are the same one, so that a short tap is never several. */
	static final float APART = 0.25f;
	/** Tries further apart than this have nothing to do with each other. */
	static final float FORGET = 1.5f;
	static final int TRIES = 3;

	private int at = -1, tries;
	private float last;

	/** The hero steps from {@code cell} at the edge. True when it is time to ask them. */
	public boolean tried(int cell, float now) {
		float since = now - last;
		if (cell != at || since < 0 || since > FORGET) tries = 0;
		else if (tries > 0 && since < APART) return false;
		at = cell;
		last = now;
		if (++tries < TRIES) return false;
		tries = 0; // whoever says no has to mean it again
		return true;
	}
}
