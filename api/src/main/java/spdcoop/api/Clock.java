package spdcoop.api;

/** Rule time in seconds. One original turn equals one second. */
public interface Clock {
	float now();

	/** Runs the action once the clock has advanced by at least this many seconds. */
	void after(float seconds, Runnable action);
}
