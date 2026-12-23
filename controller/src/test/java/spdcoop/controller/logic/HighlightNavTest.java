package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import spdcoop.controller.logic.HighlightNav.Box;

class HighlightNavTest {

    private static final float TOL = 1e-4f;

    private static List<Box> example() {
        return List.of(
            new Box(0, 0, 10, 10),   // A centre (5,5)
            new Box(20, 0, 10, 10),  // B centre (25,5)
            new Box(0, 20, 10, 10),  // C centre (5,25)
            new Box(20, 20, 10, 10)  // D centre (25,25)
        );
    }

    @Test
    void boxCentreUsesTolerance() {
        Box b = new Box(1, 2, 4, 6);
        assertEquals(3, b.cx(), TOL);
        assertEquals(5, b.cy(), TOL);
    }

    @Test
    void rule1EmptyReturnsMinusOne() {
        assertEquals(-1, HighlightNav.next(List.of(), 0, 1, 0));
    }

    @Test
    void rule1InvalidIndexPicksNearestTopLeft() {
        List<Box> boxes = List.of(
            new Box(0, 10, 10, 10), // c (5,15)
            new Box(0, 0, 10, 10),  // c (5,5)  -> smallest cy, then smallest cx
            new Box(10, 0, 10, 10)  // c (15,5)
        );
        assertEquals(1, HighlightNav.next(boxes, 9, 1, 0));
        assertEquals(1, HighlightNav.next(boxes, -1, 0, 1));
    }

    @Test
    void rule2CandidateMustBeStrictlyBeyondHalf() {
        List<Box> boxes = List.of(
            new Box(0, 0, 10, 10),    // A c (5,5)
            new Box(0.3f, 0, 10, 10), // B c (5.3,5) not strictly > 5.5
            new Box(20, 0, 10, 10)    // C c (25,5) candidate
        );
        // Only C qualifies; B is ignored despite being nearer.
        assertEquals(2, HighlightNav.next(boxes, 0, 1, 0));
    }

    @Test
    void rule3ScoreIsAlongPlusTwiceAcross() {
        List<Box> boxes = List.of(
            new Box(0, 0, 10, 10),   // A c (5,5)
            new Box(5, 0, 10, 10),   // P c (10,5) along5 across0  score 5
            new Box(1, 15, 10, 10)   // Q c (6,20) along1 across15 score 31
        );
        assertEquals(1, HighlightNav.next(boxes, 0, 1, 0));
    }

    @Test
    void rule3TieGoesToLowerIndex() {
        List<Box> boxes = List.of(
            new Box(0, 0, 10, 10),   // A c (5,5)
            new Box(5, -5, 10, 10),  // R c (10,0)  score 5+2*5 = 15
            new Box(5, 5, 10, 10)    // S c (10,10) score 5+2*5 = 15
        );
        assertEquals(1, HighlightNav.next(boxes, 0, 1, 0));
    }

    @Test
    void rule4WrapChoosesFarthestOppositeAmongQualifying() {
        List<Box> boxes = List.of(
            new Box(0, 0, 10, 10),   // A c (5,5)
            new Box(-10, 0, 10, 10), // P c (-5,5)
            new Box(-5, 0, 10, 10)   // Q c (0,5)
        );
        // No right candidate; wrap left picks the smallest cx (P) within the band.
        assertEquals(1, HighlightNav.next(boxes, 0, 1, 0));
    }

    @Test
    void rule4WrapExcludesBoxesOutsideAcrossBand() {
        List<Box> boxes = List.of(
            new Box(0, 0, 10, 10),    // A c (5,5) h=10 band=5
            new Box(0, 100, 10, 10)   // Z c (5,105) across=100 > 5
        );
        // No right candidate; Z is outside the band, so nothing qualifies -> current.
        assertEquals(0, HighlightNav.next(boxes, 0, 1, 0));
    }

    @Test
    void rule5DocumentedExamples() {
        List<Box> boxes = example();
        assertEquals(1, HighlightNav.next(boxes, 0, 1, 0));  // A right -> B
        assertEquals(2, HighlightNav.next(boxes, 0, 0, 1));  // A down  -> C
        assertEquals(3, HighlightNav.next(boxes, 1, 0, 1));  // B down  -> D
        assertEquals(0, HighlightNav.next(boxes, 1, 1, 0));  // B right -> wrap A
        assertEquals(2, HighlightNav.next(boxes, 0, 0, -1)); // A up    -> wrap C
    }

    /** The game's settings: a wide row, two half rows, and tabs along the bottom. */
    private static List<Box> settings() {
        return List.of(
            new Box(0, 0, 220, 16),    // 0 full screen
            new Box(0, 18, 109, 21),   // 1 left slider
            new Box(111, 18, 109, 21), // 2 right slider
            new Box(0, 45, 44, 20),    // 3 tabs, the first one taller
            new Box(44, 45, 44, 16),
            new Box(88, 45, 44, 16),
            new Box(132, 45, 44, 16),
            new Box(176, 45, 44, 16)
        );
    }

    @Test
    void rightFromAWideRowDoesNotJumpToATab() {
        assertEquals(0, HighlightNav.next(settings(), 0, 1, 0));
        assertEquals(0, HighlightNav.next(settings(), 0, -1, 0));
    }

    @Test
    void downFromAWideRowIsTheNextRow() {
        assertEquals(1, HighlightNav.next(settings(), 0, 0, 1));
        assertEquals(0, HighlightNav.next(settings(), 2, 0, -1));
    }

    @Test
    void rightStaysInItsRow() {
        assertEquals(2, HighlightNav.next(settings(), 1, 1, 0));
        assertEquals(1, HighlightNav.next(settings(), 2, 1, 0)); // and round
        assertEquals(5, HighlightNav.next(settings(), 4, 1, 0));
    }

    @Test
    void downFromATabIsNotTheTallerTabBesideIt() {
        assertEquals(-1, HighlightNav.direct(settings(), 4, 0, 1));
    }

    @Test
    void whatIsFarToTheSideCanStillBeReachedFromBelow() {
        List<Box> boxes = List.of(new Box(0, 50, 20, 10), new Box(200, 0, 20, 10));
        assertEquals(1, HighlightNav.next(boxes, 0, 0, -1));
    }

    /** Three slots under each other on the left, one arrow level with the middle one, what is made right of that. */
    @Test
    void besideReachesAnotherRow() {
        List<Box> table = List.of(new Box(0, 0, 10, 10), new Box(0, 12, 10, 10), new Box(0, 24, 10, 10), new Box(30, 14, 10, 6), new Box(60, 12, 10, 10));
        for (int slot = 0; slot < 3; slot++) assertEquals(3, HighlightNav.beside(table, slot, 1));
        assertEquals(4, HighlightNav.beside(table, 3, 1));
        assertEquals(1, HighlightNav.beside(table, 3, -1));
        assertEquals(-1, HighlightNav.beside(table, 4, 1));
        assertEquals(-1, HighlightNav.beside(table, 0, -1));
    }
}
