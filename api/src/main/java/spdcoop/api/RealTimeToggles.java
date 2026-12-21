package spdcoop.api;

/**
 * Where settings UIs find the active {@link RealTimeToggle}. The real-time mod installs one; with
 * it missing, {@link #get()} returns null and UIs keep the original's turn-based-only settings.
 */
public final class RealTimeToggles {
	private static volatile RealTimeToggle current;

	private RealTimeToggles() {}

	public static RealTimeToggle get() { return current; }

	public static void set(RealTimeToggle toggle) { current = toggle; }
}