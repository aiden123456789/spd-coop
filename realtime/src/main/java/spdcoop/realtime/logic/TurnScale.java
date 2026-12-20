package spdcoop.realtime.logic;

/**
 * Turns a fixed per-turn counter step into a per-second real-time change,
 * optionally accumulating fractional seconds into a whole-number step.
 */
public final class TurnScale {

    private TurnScale() {
    }

    /**
     * @param before value before the act, {@code after} value after the act,
     *               {@code step} the fixed per-turn change, {@code seconds} elapsed,
     *               {@code whole} true when the counter must stay integral,
     *               {@code carry} single-element accumulator (starts at 0).
     * @return the value the counter should have after this act.
     */
    public static double apply(double before, double after, double step,
                               double seconds, boolean whole, double[] carry) {
        if (Math.abs((after - before) - step) > 1e-6) {
            return after;
        }
        double s = (seconds < 0.0 || Double.isNaN(seconds)) ? 0.0 : seconds;
        if (!whole) {
            return before + step * s;
        }
        carry[0] += s;
        double n = Math.floor(carry[0] + 1e-6);
        carry[0] -= n;
        return before + step * n;
    }
}
