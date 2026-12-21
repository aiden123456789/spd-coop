package spdcoop.controller.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * "Switch target" cycling: orders foes clockwise around the hero starting at north
 * and returns the id of the next (+1) or previous (-1) foe.
 */
public final class TargetCycle {

    /** Offset of a foe from the hero in tiles; y grows downwards. */
    public record Foe(int id, int dx, int dy) {}

    private static final double TWO_PI = 2.0 * Math.PI;
    private static final double ANGLE_EPS = 1e-9;

    private static final Comparator<Foe> CLOCKWISE = (a, b) -> {
        double diff = angle(a) - angle(b);
        if (Math.abs(diff) > ANGLE_EPS) {
            return diff < 0.0 ? -1 : 1;
        }
        int byDistance = Long.compare(distance(a), distance(b));
        return byDistance != 0 ? byDistance : Integer.compare(a.id(), b.id());
    };

    private TargetCycle() {
    }

    /**
     * @return the next (+1) or previous (-1) foe id in clockwise order, the nearest
     *         foe id if {@code currentId} is unknown, or -1 when there are no foes.
     */
    public static int step(List<Foe> foes, int currentId, int direction) {
        if (foes == null || foes.isEmpty()) {
            return -1;
        }
        List<Foe> ordered = new ArrayList<>(foes);
        ordered.sort(CLOCKWISE);
        int dir = direction < 0 ? -1 : 1;
        int at = -1;
        for (int i = 0; i < ordered.size(); i++) {
            if (ordered.get(i).id() == currentId) {
                at = i;
                break;
            }
        }
        if (at < 0) {
            return nearest(ordered).id();
        }
        return ordered.get(Math.floorMod(at + dir, ordered.size())).id();
    }

    private static long distance(Foe f) {
        return (long) f.dx() * f.dx() + (long) f.dy() * f.dy();
    }

    private static double angle(Foe f) {
        double a = Math.atan2(f.dx(), -(double) f.dy());
        if (a < 0.0) {
            a += TWO_PI;
        }
        return a >= TWO_PI ? 0.0 : a;
    }

    private static Foe nearest(List<Foe> ordered) {
        Foe best = ordered.get(0);
        for (Foe f : ordered) {
            long d = distance(f);
            if (d < distance(best) || (d == distance(best) && f.id() < best.id())) {
                best = f;
            }
        }
        return best;
    }
}
