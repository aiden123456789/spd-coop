package spdcoop.realtime.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TurnScaleTest {

    private static final double TOL = 1e-4;

    // Rule 1: after - before differs from step -> return after, carry untouched.
    @Test
    void rule1MismatchReturnsAfterAndLeavesCarryAlone() {
        double[] carry = {0.4};
        assertEquals(9.0, TurnScale.apply(5, 9, -1, 0.25, false, carry), TOL);
        assertEquals(0.4, carry[0], TOL);

        assertEquals(3.0, TurnScale.apply(5, 3, -1, 0.5, true, carry), TOL);
        assertEquals(0.4, carry[0], TOL);

        // mismatch wins even over bad seconds
        assertEquals(7.0, TurnScale.apply(5, 7, -1, Double.NaN, true, carry), TOL);
        assertEquals(0.4, carry[0], TOL);
    }

    @Test
    void rule1UsesOneMicroUnitTolerance() {
        double[] carry = {0.0};
        // 2e-6 off the step -> not the step
        assertEquals(4.000002, TurnScale.apply(5, 4.000002, -1, 0.5, false, carry), TOL);
        // 5e-7 off the step -> still the step
        assertEquals(4.5, TurnScale.apply(5, 4.0000005, -1, 0.5, false, carry), TOL);
    }

    // Rule 2: negative or NaN seconds count as 0.
    @Test
    void rule2NegativeOrNaNSecondsCountAsZero() {
        double[] carry = {0.0};
        assertEquals(5.0, TurnScale.apply(5, 4, -1, -2.0, false, carry), TOL);
        assertEquals(5.0, TurnScale.apply(5, 4, -1, Double.NaN, false, carry), TOL);
        assertEquals(0.0, carry[0], TOL);

        assertEquals(5.0, TurnScale.apply(5, 4, -1, -0.3, true, carry), TOL);
        assertEquals(5.0, TurnScale.apply(5, 4, -1, Double.NaN, true, carry), TOL);
        assertEquals(0.0, carry[0], TOL);
    }

    // Rule 3: fractional scaling, carry never used.
    @Test
    void rule3FractionalScalingIgnoresCarry() {
        double[] carry = {0.7};
        assertEquals(4.75, TurnScale.apply(5, 4, -1, 0.25, false, carry), TOL);
        assertEquals(1.5, TurnScale.apply(0, 1, 1, 1.5, false, carry), TOL);
        assertEquals(0.7, carry[0], TOL);
    }

    // Rule 4: whole counters accumulate seconds in carry[0].
    @Test
    void rule4WholeAccumulatesUntilOneStep() {
        double[] carry = {0.0};
        assertEquals(5.0, TurnScale.apply(5, 4, -1, 0.3, true, carry), TOL);
        assertEquals(5.0, TurnScale.apply(5, 4, -1, 0.3, true, carry), TOL);
        assertEquals(5.0, TurnScale.apply(5, 4, -1, 0.3, true, carry), TOL);
        assertEquals(4.0, TurnScale.apply(5, 4, -1, 0.3, true, carry), TOL);
        assertEquals(0.2, carry[0], TOL);
    }

    @Test
    void rule4EpsilonRoundsNearWholeCarryUp() {
        double[] carry = {0.0};
        assertEquals(4.0, TurnScale.apply(5, 4, -1, 0.9999999, true, carry), TOL);
        assertEquals(0.0, carry[0], TOL);
    }

    // Rule 5: carry has length 1, starts at 0, step may be negative or positive.
    @Test
    void rule5FreshCarryStartsAtZeroForBothStepSigns() {
        double[] carry = new double[1];
        assertEquals(0.0, carry[0], TOL);

        assertEquals(0.0, TurnScale.apply(0, 1, 1, 0.4, true, carry), TOL);
        assertEquals(0.0, TurnScale.apply(0, 1, 1, 0.4, true, carry), TOL);
        assertEquals(1.0, TurnScale.apply(0, 1, 1, 0.4, true, carry), TOL);
        assertEquals(0.2, carry[0], TOL);

        double[] neg = new double[1];
        assertEquals(5.0, TurnScale.apply(5, 4, -1, 0.5, true, neg), TOL);
        assertEquals(4.0, TurnScale.apply(5, 4, -1, 0.5, true, neg), TOL);
        assertEquals(0.0, neg[0], TOL);
    }
}
