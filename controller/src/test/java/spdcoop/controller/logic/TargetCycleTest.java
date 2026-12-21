package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import spdcoop.controller.logic.TargetCycle.Foe;

class TargetCycleTest {

    private static final double TOL = 1e-4;

    private static void assertClose(double expected, double actual) {
        assertEquals(expected, actual, TOL);
    }

    /** Rule 5 sample: 1 = north, 2 = east, 3 = south, 4 = west. */
    private static List<Foe> sample() {
        return List.of(new Foe(1, 0, -2), new Foe(2, 2, 0), new Foe(3, 0, 3), new Foe(4, -1, 0));
    }

    // Rule 1
    @Test
    void rule1_emptyFoeListReturnsMinusOne() {
        assertEquals(-1, TargetCycle.step(List.of(), 1, 1));
        assertEquals(-1, TargetCycle.step(List.of(), 7, -1));
        assertEquals(-1, TargetCycle.step(null, 1, 1));
    }

    // Rule 2
    @Test
    void rule2_clockwiseOrderStartingAtNorth() {
        List<Foe> foes = sample();
        assertEquals(2, TargetCycle.step(foes, 1, 1)); // N -> E
        assertEquals(3, TargetCycle.step(foes, 2, 1)); // E -> S
        assertEquals(4, TargetCycle.step(foes, 3, 1)); // S -> W
        assertEquals(1, TargetCycle.step(foes, 4, 1)); // W -> N
    }

    // Rule 2
    @Test
    void rule2_diagonalFoesSitBetweenCardinals() {
        List<Foe> foes = List.of(new Foe(1, 0, -2), new Foe(5, 1, -1), new Foe(2, 2, 0),
                new Foe(3, 0, 3), new Foe(4, -1, 0), new Foe(6, -3, -3));
        assertEquals(5, TargetCycle.step(foes, 1, 1)); // N -> NE
        assertEquals(2, TargetCycle.step(foes, 5, 1)); // NE -> E
        assertEquals(3, TargetCycle.step(foes, 2, 1)); // E -> S
        assertEquals(4, TargetCycle.step(foes, 3, 1)); // S -> SW
        assertEquals(6, TargetCycle.step(foes, 4, 1)); // SW -> NW
        assertEquals(1, TargetCycle.step(foes, 6, 1)); // NW -> N
    }

    // Rule 2
    @Test
    void rule2_angleTiesBrokenByDistanceThenId() {
        List<Foe> sameBearing = List.of(new Foe(5, 0, -4), new Foe(2, 0, -2));
        assertEquals(2, TargetCycle.step(sameBearing, 5, 1)); // nearer first
        assertEquals(5, TargetCycle.step(sameBearing, 2, -1));

        List<Foe> sameSpot = List.of(new Foe(7, 1, -1), new Foe(3, 1, -1));
        assertEquals(3, TargetCycle.step(sameSpot, 7, 1)); // lower id first
        assertEquals(7, TargetCycle.step(sameSpot, 3, -1));
    }

    // Rule 2 (floats compared with a tolerance)
    @Test
    void rule2_anglesWithinToleranceCountAsTies() {
        Foe near = new Foe(1, 1, -1000);
        Foe far = new Foe(2, 2, -2000);
        assertClose(Math.atan2(near.dx(), -near.dy()), Math.atan2(far.dx(), -far.dy()));
        List<Foe> foes = List.of(far, near);
        assertEquals(2, TargetCycle.step(foes, 1, 1)); // same bearing, nearer first
        assertEquals(1, TargetCycle.step(foes, 2, -1));
    }

    // Rule 3
    @Test
    void rule3_unknownCurrentIdReturnsNearestFoe() {
        List<Foe> foes = sample();
        assertEquals(4, TargetCycle.step(foes, 99, 1));
        assertEquals(4, TargetCycle.step(foes, 99, -1));
        assertEquals(4, TargetCycle.step(foes, 0, 1));
        assertEquals(3, TargetCycle.step(List.of(new Foe(3, 5, -5)), 99, -1));
    }

    // Rule 3
    @Test
    void rule3_nearestTiesBrokenByLowerId() {
        List<Foe> foes = List.of(new Foe(9, 1, 0), new Foe(2, -1, 0), new Foe(5, 0, -5));
        assertEquals(2, TargetCycle.step(foes, 42, 1));
        assertEquals(2, TargetCycle.step(foes, 42, -1));
    }

    // Rule 4
    @Test
    void rule4_wrapsAroundInBothDirections() {
        List<Foe> foes = sample();
        assertEquals(2, TargetCycle.step(foes, 1, 1));
        assertEquals(4, TargetCycle.step(foes, 1, -1));
        assertEquals(1, TargetCycle.step(foes, 4, 1));
        assertEquals(1, TargetCycle.step(foes, 2, -1)); // before E comes N (spec rule 4)
    }

    // Rule 4
    @Test
    void rule4_singleFoeReturnsItself() {
        List<Foe> one = List.of(new Foe(7, 3, -4));
        assertEquals(7, TargetCycle.step(one, 7, 1));
        assertEquals(7, TargetCycle.step(one, 7, -1));
    }

    // Rule 5
    @Test
    void rule5_documentedExamples() {
        List<Foe> foes = sample();
        assertEquals(2, TargetCycle.step(foes, 1, 1));
        assertEquals(4, TargetCycle.step(foes, 1, -1));
        assertEquals(1, TargetCycle.step(foes, 4, 1));
        assertEquals(4, TargetCycle.step(foes, 99, 1));
    }

    @Test
    void callerListIsNotModified() {
        List<Foe> foes = new ArrayList<>(sample());
        assertEquals(2, TargetCycle.step(foes, 1, 1));
        assertEquals(sample(), foes);
    }
}
