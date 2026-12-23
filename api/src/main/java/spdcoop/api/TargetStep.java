package spdcoop.api;

import java.util.List;

/** Which enemy a stick or a key means: the one that way from the hero, or that way from the one aimed at now. */
public final class TargetStep {
	/** Where an enemy is, in tiles from the hero. y grows downwards. */
	public record Foe(int id, int dx, int dy) {}

	/** Cosine of the widest angle between the push and an enemy: less than 45 degrees from the hero, 60 from another enemy. */
	private static final double CLOSE = 1e-6, FIRST = Math.cos(Math.toRadians(45)) + 2 * CLOSE, NEXT = 0.5;

	private TargetStep() {}

	/** The nearest enemy in the direction (x, y) from the hero, or -1. */
	public static int first(List<Foe> foes, double x, double y) { return pick(foes, -1, 0, 0, x, y, FIRST, 0); }

	/** The enemy to go to from {@code current} when pushed towards (x, y), or -1 if there is none that way. */
	public static int next(List<Foe> foes, int current, double x, double y) {
		for (Foe f : foes) if (f.id() == current) return pick(foes, current, f.dx(), f.dy(), x, y, NEXT, 1);
		return first(foes, x, y);
	}

	/** {@code aside}: how much a tile off to the side counts on top of the distance. */
	private static int pick(List<Foe> foes, int but, int fromX, int fromY, double x, double y, double widest, double aside) {
		double length = Math.hypot(x, y);
		if (length < CLOSE) return -1;
		int best = -1;
		double least = Double.MAX_VALUE;
		for (Foe f : foes) {
			double dx = f.dx() - fromX, dy = f.dy() - fromY, far = Math.hypot(dx, dy);
			if (f.id() == but || far == 0) continue;
			double along = (dx * x + dy * y) / length;
			if (along < far * widest - CLOSE) continue;
			double cost = far + aside * Math.abs(dx * y - dy * x) / length;
			if (cost > least + CLOSE || Math.abs(cost - least) <= CLOSE && f.id() > best) continue;
			best = f.id();
			least = cost;
		}
		return best;
	}
}
