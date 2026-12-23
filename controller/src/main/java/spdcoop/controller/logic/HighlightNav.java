package spdcoop.controller.logic;

import java.util.List;

/**
 * Moves a highlight between on-screen buttons with a direction pad,
 * like a game-console menu. Screen coordinates: x grows right, y grows down.
 */
public final class HighlightNav {

    private HighlightNav() {
    }

    /** Axis-aligned button rectangle. */
    public record Box(float x, float y, float w, float h) {
        public float cx() {
            return x + w / 2;
        }

        public float cy() {
            return y + h / 2;
        }
    }

    /**
     * Returns the index the highlight should move to, or {@code -1} when there are no boxes.
     */
    public static int next(List<Box> boxes, int current, int dx, int dy) {
        if (boxes == null || boxes.isEmpty()) {
            return -1;
        }
        if (current < 0 || current >= boxes.size()) {
            return nearestTopLeft(boxes);
        }

        Box cur = boxes.get(current);
        int best = direct(boxes, current, dx, dy);
        if (best >= 0) {
            return best;
        }

        // Wrap: farthest in the opposite direction, within the across-axis band.
        float limit = (dx != 0) ? cur.h() / 2f : cur.w() / 2f;
        boolean wantSmallest = (dx != 0) ? dx > 0 : dy > 0;
        int wrap = -1;
        float bestExtreme = Float.NaN;
        for (int i = 0; i < boxes.size(); i++) {
            if (i == current) {
                continue;
            }
            Box b = boxes.get(i);
            float across = (dx != 0) ? Math.abs(b.cy() - cur.cy()) : Math.abs(b.cx() - cur.cx());
            if (across > limit) {
                continue;
            }
            float extreme = (dx != 0) ? b.cx() : b.cy();
            if (wrap < 0 || (wantSmallest ? extreme < bestExtreme : extreme > bestExtreme)) {
                bestExtreme = extreme;
                wrap = i;
            }
        }
        return wrap >= 0 ? wrap : current;
    }

    /**
     * The same without going round to the other end: {@code -1} when nothing lies that way.
     *
     * <p>To the side, only what is in the same row counts. Up and down, what is over or under comes
     * first, and then whatever is further up or down at all, so that everything can be reached.
     */
    public static int direct(List<Box> boxes, int current, int dx, int dy) {
        if (current < 0 || current >= boxes.size()) {
            return -1;
        }
        Box cur = boxes.get(current);
        int best = -1;
        float bestScore = Float.MAX_VALUE;
        boolean bestInLine = false;
        for (int i = 0; i < boxes.size(); i++) {
            if (i == current) {
                continue;
            }
            Box b = boxes.get(i);
            boolean row = meet(cur.y(), cur.h(), b.y(), b.h());
            boolean column = meet(cur.x(), cur.w(), b.x(), b.w());
            float along = dx != 0 ? (b.cx() - cur.cx()) * dx : (b.cy() - cur.cy()) * dy;
            float across = dx != 0 ? Math.abs(b.cy() - cur.cy()) : Math.abs(b.cx() - cur.cx());
            if (along <= 0.5f || (dx != 0 ? !row : row && !column)) {
                continue;
            }
            boolean inLine = dx != 0 || column || along >= across;
            // Of what is under a wide row the nearest comes first, not what is under its middle.
            float apart = dx != 0 ? gap(cur.y(), cur.h(), b.y(), b.h()) : gap(cur.x(), cur.w(), b.x(), b.w());
            float score = along + 2 * apart + across / 10;
            if (inLine == bestInLine ? score < bestScore : inLine) {
                bestScore = score;
                bestInLine = inLine;
                best = i;
            }
        }
        return best;
    }

    /** The nearest one to the side at all, in whatever row, or {@code -1}. For screens whose columns do not line up. */
    public static int beside(List<Box> boxes, int current, int dx) {
        if (current < 0 || current >= boxes.size()) {
            return -1;
        }
        Box cur = boxes.get(current);
        int best = -1;
        float bestScore = Float.MAX_VALUE;
        for (int i = 0; i < boxes.size(); i++) {
            Box b = boxes.get(i);
            if (i == current || meet(cur.x(), cur.w(), b.x(), b.w()) || (b.cx() - cur.cx()) * dx <= 0) {
                continue;
            }
            float score = (b.cx() - cur.cx()) * dx + 2 * gap(cur.y(), cur.h(), b.y(), b.h());
            if (score < bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }

    /** How far apart two stretches are, or 0 if they touch. */
    private static float gap(float a, float aSize, float b, float bSize) {
        return Math.max(0, Math.max(a, b) - Math.min(a + aSize, b + bSize));
    }

    /** Whether two stretches have more in common than an edge. */
    private static boolean meet(float a, float aSize, float b, float bSize) {
        return Math.min(a + aSize, b + bSize) - Math.max(a, b) > 1;
    }

    /** Index of the box nearest the top-left corner: where a menu's focus starts. */
    public static int nearestTopLeft(List<Box> boxes) {
        int best = 0;
        float bestCy = boxes.get(0).cy();
        float bestCx = boxes.get(0).cx();
        for (int i = 1; i < boxes.size(); i++) {
            Box b = boxes.get(i);
            float cy = b.cy();
            float cx = b.cx();
            if (cy < bestCy || (cy == bestCy && cx < bestCx)) {
                bestCy = cy;
                bestCx = cx;
                best = i;
            }
        }
        return best;
    }
}
