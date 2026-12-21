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
        int best = -1;
        float bestScore = Float.MAX_VALUE;

        for (int i = 0; i < boxes.size(); i++) {
            if (i == current) {
                continue;
            }
            Box b = boxes.get(i);
            float along;
            float across;
            boolean candidate;
            if (dx != 0) {
                if (dx > 0) {
                    candidate = b.cx() > cur.cx() + 0.5f;
                    along = b.cx() - cur.cx();
                } else {
                    candidate = b.cx() < cur.cx() - 0.5f;
                    along = cur.cx() - b.cx();
                }
                across = Math.abs(b.cy() - cur.cy());
            } else {
                if (dy > 0) {
                    candidate = b.cy() > cur.cy() + 0.5f;
                    along = b.cy() - cur.cy();
                } else {
                    candidate = b.cy() < cur.cy() - 0.5f;
                    along = cur.cy() - b.cy();
                }
                across = Math.abs(b.cx() - cur.cx());
            }
            if (!candidate) {
                continue;
            }
            float score = along + 2 * across;
            if (score < bestScore) {
                bestScore = score;
                best = i;
            }
        }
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
