package spdcoop.controller.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StickMathTest {

    private static final float TOL = 1e-4f;

    /** x component of a stick pushed towards the given clockwise-from-north angle. */
    private static float sx(double deg) {
        return (float) Math.sin(Math.toRadians(deg));
    }

    /** y component (screen style, down-positive) of the same push. */
    private static float sy(double deg) {
        return (float) -Math.cos(Math.toRadians(deg));
    }

    // ---- Rule 1: magnitude ----

    @Test
    void magnitudeIsZeroInsideDeadZone() {
        assertEquals(0.0f, StickMath.magnitude(0.0f, 0.0f, 0.2f), TOL);
        assertEquals(0.0f, StickMath.magnitude(0.1f, 0.1f, 0.2f), TOL);
        assertEquals(0.0f, StickMath.magnitude(0.2f, 0.0f, 0.2f), TOL); // r == deadZone
    }

    @Test
    void magnitudeRescalesAboveDeadZone() {
        assertEquals(0.5f, StickMath.magnitude(0.5f, 0.0f, 0.0f), TOL);
        assertEquals(0.4444444f, StickMath.magnitude(0.3f, 0.4f, 0.1f), TOL);
        assertEquals(1.0f, StickMath.magnitude(0.6f, 0.8f, 0.2f), TOL);
    }

    @Test
    void magnitudeClampsRadiusToOne() {
        assertEquals(1.0f, StickMath.magnitude(10.0f, 0.0f, 0.0f), TOL);
        assertEquals(1.0f, StickMath.magnitude(-3.0f, -4.0f, 0.5f), TOL);
        assertEquals(1.0f, StickMath.magnitude(1.0f, 0.0f, 0.95f), TOL);
    }

    @Test
    void magnitudeClampsDeadZoneToRange() {
        assertEquals(1.0f, StickMath.magnitude(1.0f, 0.0f, 2.0f), TOL);   // dz -> 0.95
        assertEquals(0.5f, StickMath.magnitude(0.5f, 0.0f, -1.0f), TOL);  // dz -> 0
        assertEquals(0.0f, StickMath.magnitude(0.95f, 0.0f, 0.95f), TOL);
        assertEquals(0.2f, StickMath.magnitude(0.96f, 0.0f, 0.95f), TOL);
    }

    // ---- Rule 2: dead zone yields no direction ----

    @Test
    void directionIsMinusOneInsideDeadZone() {
        assertEquals(-1, StickMath.direction(0.1f, 0.1f, 0.2f, -1));
        assertEquals(-1, StickMath.direction(0.0f, 0.0f, 0.0f, -1));
        assertEquals(-1, StickMath.direction(0.05f, 0.0f, 0.2f, 3)); // previous ignored
    }

    @Test
    void directionExistsAsSoonAsMagnitudeIsPositive() {
        assertEquals(2, StickMath.direction(0.5f, 0.0f, 0.2f, -1));
        assertEquals(0, StickMath.direction(sx(25), sy(25), 0.5f, 0));
    }

    // ---- Rule 3: angle clockwise from north, rounded to a sector ----

    @Test
    void directionMatchesCardinalsAndDiagonals() {
        assertEquals(0, StickMath.direction(0.0f, -1.0f, 0.0f, -1));
        assertEquals(2, StickMath.direction(1.0f, 0.0f, 0.0f, -1));
        assertEquals(4, StickMath.direction(0.0f, 1.0f, 0.0f, -1));
        assertEquals(6, StickMath.direction(-1.0f, 0.0f, 0.0f, -1));
        assertEquals(1, StickMath.direction(0.7f, -0.7f, 0.0f, -1));
        assertEquals(3, StickMath.direction(0.7f, 0.7f, 0.0f, -1));
        assertEquals(5, StickMath.direction(-0.7f, 0.7f, 0.0f, -1));
        assertEquals(7, StickMath.direction(-0.7f, -0.7f, 0.0f, -1));
    }

    @Test
    void directionRoundsToNearestSectorCentre() {
        assertEquals(0, StickMath.direction(sx(22), sy(22), 0.0f, -1));
        assertEquals(1, StickMath.direction(sx(23), sy(23), 0.0f, -1));
        assertEquals(1, StickMath.direction(sx(44), sy(44), 0.0f, -1));
        assertEquals(4, StickMath.direction(sx(200), sy(200), 0.0f, -1));
    }

    @Test
    void directionWrapsAtNorth() {
        assertEquals(0, StickMath.direction(sx(359), sy(359), 0.0f, -1));
        assertEquals(0, StickMath.direction(sx(350), sy(350), 0.0f, -1));
        assertEquals(0, StickMath.direction(sx(340), sy(340), 0.0f, -1));
    }

    // ---- Rule 4: hysteresis ----

    @Test
    void hysteresisKeepsPreviousInsideThirtyDegrees() {
        assertEquals(1, StickMath.direction(sx(25), sy(25), 0.0f, -1));
        assertEquals(0, StickMath.direction(sx(25), sy(25), 0.0f, 0));
        assertEquals(1, StickMath.direction(sx(31), sy(31), 0.0f, 0));
    }

    @Test
    void hysteresisMeasuresShortWayRoundTheCircle() {
        assertEquals(7, StickMath.direction(sx(330), sy(330), 0.0f, -1));
        assertEquals(0, StickMath.direction(sx(330), sy(330), 0.0f, 0));
        assertEquals(7, StickMath.direction(sx(340), sy(340), 0.0f, 7)); // 25 deg from NW: held (spec rule 4)
        assertEquals(3, StickMath.direction(sx(155), sy(155), 0.0f, -1));
        assertEquals(4, StickMath.direction(sx(155), sy(155), 0.0f, 4));
    }

    @Test
    void hysteresisIgnoresInvalidPrevious() {
        assertEquals(1, StickMath.direction(sx(25), sy(25), 0.0f, 8));
        assertEquals(1, StickMath.direction(sx(25), sy(25), 0.0f, -2));
        assertEquals(1, StickMath.direction(sx(25), sy(25), 0.0f, 99));
    }

    // ---- Rule 5: worked examples ----

    @Test
    void documentedExamples() {
        assertEquals(0, StickMath.direction(0.0f, -1.0f, 0.0f, -1));
        assertEquals(2, StickMath.direction(1.0f, 0.0f, 0.0f, -1));
        assertEquals(4, StickMath.direction(0.0f, 1.0f, 0.0f, -1));
        assertEquals(6, StickMath.direction(-1.0f, 0.0f, 0.0f, -1));
        assertEquals(1, StickMath.direction(0.7f, -0.7f, 0.0f, -1));
        assertEquals(-1, StickMath.direction(0.1f, 0.1f, 0.2f, -1));
        assertEquals(1, StickMath.direction(sx(25), sy(25), 0.0f, -1));
        assertEquals(0, StickMath.direction(sx(25), sy(25), 0.0f, 0));
        assertEquals(1, StickMath.direction(sx(31), sy(31), 0.0f, 0));
    }
}
