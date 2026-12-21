package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PadLayoutTest {

    private static final int[] ALL_CODES = {
        PadLayout.A, PadLayout.B, PadLayout.X, PadLayout.Y,
        PadLayout.L1, PadLayout.R1, PadLayout.L2, PadLayout.R2,
        PadLayout.THUMBL, PadLayout.THUMBR, PadLayout.START, PadLayout.SELECT,
        PadLayout.DPAD_UP, PadLayout.DPAD_DOWN, PadLayout.DPAD_LEFT, PadLayout.DPAD_RIGHT,
        PadLayout.DPAD_UP_PAD, PadLayout.DPAD_DOWN_PAD, PadLayout.DPAD_LEFT_PAD, PadLayout.DPAD_RIGHT_PAD,
        -1, 0, 18, 23, 98, 101, 110, 999, 1000, 1023, 5000
    };

    // Rule 1
    @Test
    void nameMapsEveryKnownButton() {
        assertEquals("A", PadLayout.name(PadLayout.A));
        assertEquals("B", PadLayout.name(PadLayout.B));
        assertEquals("X", PadLayout.name(PadLayout.X));
        assertEquals("Y", PadLayout.name(PadLayout.Y));
        assertEquals("Left bumper", PadLayout.name(PadLayout.L1));
        assertEquals("Right bumper", PadLayout.name(PadLayout.R1));
        assertEquals("Left trigger", PadLayout.name(PadLayout.L2));
        assertEquals("Right trigger", PadLayout.name(PadLayout.R2));
        assertEquals("Left stick click", PadLayout.name(PadLayout.THUMBL));
        assertEquals("Right stick click", PadLayout.name(PadLayout.THUMBR));
        assertEquals("Start", PadLayout.name(PadLayout.START));
        assertEquals("Select", PadLayout.name(PadLayout.SELECT));
        assertEquals("Up", PadLayout.name(PadLayout.DPAD_UP));
        assertEquals("Down", PadLayout.name(PadLayout.DPAD_DOWN));
        assertEquals("Left", PadLayout.name(PadLayout.DPAD_LEFT));
        assertEquals("Right", PadLayout.name(PadLayout.DPAD_RIGHT));
        assertEquals("Up", PadLayout.name(PadLayout.DPAD_UP_PAD));
        assertEquals("Down", PadLayout.name(PadLayout.DPAD_DOWN_PAD));
        assertEquals("Left", PadLayout.name(PadLayout.DPAD_LEFT_PAD));
        assertEquals("Right", PadLayout.name(PadLayout.DPAD_RIGHT_PAD));
    }

    @Test
    void padDpadCodesAreOffsetByThousand() {
        assertEquals(PadLayout.DPAD_UP + PadLayout.DPAD_OFFSET, PadLayout.DPAD_UP_PAD);
        assertEquals(PadLayout.DPAD_DOWN + PadLayout.DPAD_OFFSET, PadLayout.DPAD_DOWN_PAD);
        assertEquals(PadLayout.DPAD_LEFT + PadLayout.DPAD_OFFSET, PadLayout.DPAD_LEFT_PAD);
        assertEquals(PadLayout.DPAD_RIGHT + PadLayout.DPAD_OFFSET, PadLayout.DPAD_RIGHT_PAD);
    }

    @Test
    void nameIsNullForUnknownCodes() {
        assertNull(PadLayout.name(-1));
        assertNull(PadLayout.name(0));
        assertNull(PadLayout.name(98));
        assertNull(PadLayout.name(101));
        assertNull(PadLayout.name(110));
        assertNull(PadLayout.name(1000));
        assertNull(PadLayout.name(1023));
        assertNull(PadLayout.name(5000));
    }

    // Rule 2
    @Test
    void hotbarSlotForFaceButtons() {
        assertEquals(0, PadLayout.hotbarSlot(PadLayout.A));
        assertEquals(1, PadLayout.hotbarSlot(PadLayout.B));
        assertEquals(2, PadLayout.hotbarSlot(PadLayout.X));
        assertEquals(3, PadLayout.hotbarSlot(PadLayout.Y));
    }

    @Test
    void hotbarSlotIsMinusOneForEverythingElse() {
        assertEquals(-1, PadLayout.hotbarSlot(PadLayout.L1));
        assertEquals(-1, PadLayout.hotbarSlot(PadLayout.R1));
        assertEquals(-1, PadLayout.hotbarSlot(PadLayout.L2));
        assertEquals(-1, PadLayout.hotbarSlot(PadLayout.R2));
        assertEquals(-1, PadLayout.hotbarSlot(PadLayout.THUMBL));
        assertEquals(-1, PadLayout.hotbarSlot(PadLayout.THUMBR));
        assertEquals(-1, PadLayout.hotbarSlot(PadLayout.START));
        assertEquals(-1, PadLayout.hotbarSlot(PadLayout.SELECT));
        assertEquals(-1, PadLayout.hotbarSlot(PadLayout.DPAD_UP));
        assertEquals(-1, PadLayout.hotbarSlot(PadLayout.DPAD_RIGHT_PAD));
        assertEquals(-1, PadLayout.hotbarSlot(98));
        assertEquals(-1, PadLayout.hotbarSlot(5000));
    }

    // Rule 3
    @Test
    void bumpersZoomOnlyInTurnBased() {
        for (int code : new int[] {PadLayout.L1, PadLayout.R1}) {
            assertEquals("Zoom", PadLayout.action(code, PadLayout.Mode.TURN_BASED));
            assertEquals("Previous / next target", PadLayout.action(code, PadLayout.Mode.REAL_TIME_AUTO));
            assertEquals("Previous / next target", PadLayout.action(code, PadLayout.Mode.REAL_TIME_MANUAL));
        }
    }

    @Test
    void leftTriggerDiffersPerMode() {
        assertEquals("Right-click", PadLayout.action(PadLayout.L2, PadLayout.Mode.TURN_BASED));
        assertEquals("Hold: stop attacking", PadLayout.action(PadLayout.L2, PadLayout.Mode.REAL_TIME_AUTO));
        assertEquals("Hold: stay on target", PadLayout.action(PadLayout.L2, PadLayout.Mode.REAL_TIME_MANUAL));
    }

    @Test
    void rightTriggerIsAlwaysClickAtCursor() {
        for (PadLayout.Mode mode : PadLayout.Mode.values()) {
            assertEquals("Click at cursor", PadLayout.action(PadLayout.R2, mode));
        }
    }

    @Test
    void rightStickClickDiffersPerMode() {
        assertEquals("Click at cursor", PadLayout.action(PadLayout.THUMBR, PadLayout.Mode.TURN_BASED));
        assertEquals("Switch auto / manual", PadLayout.action(PadLayout.THUMBR, PadLayout.Mode.REAL_TIME_AUTO));
        assertEquals("Click at cursor", PadLayout.action(PadLayout.THUMBR, PadLayout.Mode.REAL_TIME_MANUAL));
    }

    @Test
    void leftStickClickIsAlwaysWaitOrPickUp() {
        for (PadLayout.Mode mode : PadLayout.Mode.values()) {
            assertEquals("Wait or pick up", PadLayout.action(PadLayout.THUMBL, mode));
        }
    }

    @Test
    void startAndSelectAreModeIndependent() {
        for (PadLayout.Mode mode : PadLayout.Mode.values()) {
            assertEquals("Menu", PadLayout.action(PadLayout.START, mode));
            assertEquals("Journal", PadLayout.action(PadLayout.SELECT, mode));
        }
    }

    @Test
    void faceAndDpadButtonsAreContextDependent() {
        int[] contextCodes = {
            PadLayout.A, PadLayout.B, PadLayout.X, PadLayout.Y,
            PadLayout.DPAD_UP, PadLayout.DPAD_DOWN, PadLayout.DPAD_LEFT, PadLayout.DPAD_RIGHT,
            PadLayout.DPAD_UP_PAD, PadLayout.DPAD_DOWN_PAD, PadLayout.DPAD_LEFT_PAD, PadLayout.DPAD_RIGHT_PAD
        };
        for (int code : contextCodes) {
            for (PadLayout.Mode mode : PadLayout.Mode.values()) {
                assertNull(PadLayout.action(code, mode), "code " + code + " in " + mode);
            }
        }
    }

    @Test
    void actionIsNullForUnknownCodeAndNullArguments() {
        for (PadLayout.Mode mode : PadLayout.Mode.values()) {
            assertNull(PadLayout.action(98, mode));
            assertNull(PadLayout.action(5000, mode));
        }
        assertNull(PadLayout.action(PadLayout.A, null));
    }

    // Rule 4
    @Test
    void isFaceIsTrueExactlyForFaceButtons() {
        assertTrue(PadLayout.isFace(PadLayout.A));
        assertTrue(PadLayout.isFace(PadLayout.B));
        assertTrue(PadLayout.isFace(PadLayout.X));
        assertTrue(PadLayout.isFace(PadLayout.Y));
        assertFalse(PadLayout.isFace(PadLayout.L1));
        assertFalse(PadLayout.isFace(PadLayout.R1));
        assertFalse(PadLayout.isFace(PadLayout.L2));
        assertFalse(PadLayout.isFace(PadLayout.R2));
        assertFalse(PadLayout.isFace(PadLayout.THUMBL));
        assertFalse(PadLayout.isFace(PadLayout.THUMBR));
        assertFalse(PadLayout.isFace(PadLayout.START));
        assertFalse(PadLayout.isFace(PadLayout.SELECT));
        assertFalse(PadLayout.isFace(PadLayout.DPAD_UP));
        assertFalse(PadLayout.isFace(PadLayout.DPAD_DOWN));
        assertFalse(PadLayout.isFace(PadLayout.DPAD_LEFT));
        assertFalse(PadLayout.isFace(PadLayout.DPAD_RIGHT));
        assertFalse(PadLayout.isFace(PadLayout.DPAD_UP_PAD));
        assertFalse(PadLayout.isFace(PadLayout.DPAD_DOWN_PAD));
        assertFalse(PadLayout.isFace(PadLayout.DPAD_LEFT_PAD));
        assertFalse(PadLayout.isFace(PadLayout.DPAD_RIGHT_PAD));
        assertFalse(PadLayout.isFace(98));
        assertFalse(PadLayout.isFace(5000));
    }

    // Rule 5
    @Test
    void everyLookupIsAPureFunctionOfItsArguments() {
        for (int code : ALL_CODES) {
            assertEquals(PadLayout.name(code), PadLayout.name(code));
            assertEquals(PadLayout.hotbarSlot(code), PadLayout.hotbarSlot(code));
            assertEquals(PadLayout.isFace(code), PadLayout.isFace(code));
            for (PadLayout.Mode mode : PadLayout.Mode.values()) {
                assertEquals(PadLayout.action(code, mode), PadLayout.action(code, mode));
            }
        }
    }

    @Test
    void equalArgumentsGiveEqualResultsAcrossInstancesOfCalls() {
        assertEquals(PadLayout.name(PadLayout.L2), PadLayout.name(104));
        assertEquals(PadLayout.hotbarSlot(PadLayout.Y), PadLayout.hotbarSlot(100));
        assertEquals(PadLayout.action(PadLayout.THUMBR, PadLayout.Mode.REAL_TIME_AUTO),
                PadLayout.action(107, PadLayout.Mode.REAL_TIME_AUTO));
        assertEquals(PadLayout.isFace(PadLayout.A), PadLayout.isFace(96));
    }
}
