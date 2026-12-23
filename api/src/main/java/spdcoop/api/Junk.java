package spdcoop.api;

/** An item the player can mark to be sold with everything else they do not want. */
public interface Junk {
	boolean spdcoop$junk();
	void spdcoop$junk(boolean is);

	static boolean is(Object item) { return item instanceof Junk j && j.spdcoop$junk(); }
}
