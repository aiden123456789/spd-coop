package spdcoop.api;

/**
 * Where input mods find the active {@link HeroControl}. The real-time mod installs one; with it
 * missing, {@link #get()} returns null and input mods keep the original's turn-based behaviour.
 */
public final class HeroControls {
	private static volatile HeroControl current;

	private HeroControls() {}

	public static HeroControl get() { return current; }

	public static void set(HeroControl control) { current = control; }
}
