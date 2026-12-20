package spdcoop.realtime.logic;

/** Turns frame times into a whole number of fixed simulation steps. */
public final class FixedStep {
	private static final double EPS = 1e-6;
	private final float step;
	private final int maxSteps;
	private double acc;

	public FixedStep(float step, int maxSteps) {
		if (!(step > 0)) throw new IllegalArgumentException("step must be > 0");
		this.step = step;
		this.maxSteps = Math.max(1, maxSteps);
	}

	public int advance(float elapsed) {
		if (elapsed > 0) acc += elapsed;
		int n = (int) Math.floor(acc / step + EPS);
		if (n > maxSteps) { n = maxSteps; acc = 0; return n; }
		acc = Math.max(0, acc - n * (double) step);
		return n;
	}

	public float step() { return step; }
}
