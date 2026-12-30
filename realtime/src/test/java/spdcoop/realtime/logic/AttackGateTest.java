package spdcoop.realtime.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AttackGateTest {

    private static final float EPS = 1e-4f;

    // Rule 1: a new gate is not engaged, readyAt is 0, ready(now) true for now >= 0.
    @Test
    void rule1NewGateIsIdleAndReady() {
        AttackGate gate = new AttackGate();
        assertFalse(gate.engaged());
        assertEquals(0f, gate.readyAt(), EPS);
        assertTrue(gate.ready(0f));
        assertTrue(gate.ready(0.5f));
        assertTrue(gate.ready(120f));
    }

    // Rule 2: ready(now) is true exactly when now >= readyAt.
    @Test
    void rule2ReadyComparesAgainstReadyAt() {
        AttackGate gate = new AttackGate();
        gate.engage(10f, 3f);
        assertEquals(13f, gate.readyAt(), EPS);
        assertFalse(gate.ready(12.999f));
        assertFalse(gate.ready(9f));
        assertTrue(gate.ready(13f));
        assertTrue(gate.ready(13.001f));
        assertTrue(gate.ready(99f));
    }

    // Rule 3: engage marks engaged and raises readyAt; a second engage does nothing.
    @Test
    void rule3EngageSetsReadyAtAndIgnoresRepeat() {
        AttackGate gate = new AttackGate();
        gate.engage(5f, 2f);
        assertTrue(gate.engaged());
        assertEquals(7f, gate.readyAt(), EPS);

        // Already engaged: later engage calls are ignored entirely.
        gate.engage(1f, 100f);
        assertTrue(gate.engaged());
        assertEquals(7f, gate.readyAt(), EPS);

        gate.engage(20f, 0.5f);
        assertEquals(7f, gate.readyAt(), EPS);
        assertFalse(gate.ready(6.999f));
        assertTrue(gate.ready(7f));
    }

    // Rule 3 (max): engaging never moves readyAt backwards.
    @Test
    void rule3EngageNeverLowersReadyAt() {
        AttackGate gate = new AttackGate();
        gate.attacked(30f, 5f);
        assertEquals(35f, gate.readyAt(), EPS);
        gate.engage(1f, 1f);
        assertTrue(gate.engaged());
        assertEquals(35f, gate.readyAt(), EPS);
    }

    // Rule 4: disengage clears the flag but keeps readyAt.
    @Test
    void rule4DisengageKeepsReadyAt() {
        AttackGate gate = new AttackGate();
        gate.engage(5f, 2f);
        gate.disengage();
        assertFalse(gate.engaged());
        assertEquals(7f, gate.readyAt(), EPS);
        assertFalse(gate.ready(6.999f));
        assertTrue(gate.ready(7f));

        // Disengaging twice is harmless and re-engaging works again.
        gate.disengage();
        assertFalse(gate.engaged());
        gate.engage(8f, 1f);
        assertTrue(gate.engaged());
        assertEquals(9f, gate.readyAt(), EPS);
    }

    // Rule 5: attacked sets readyAt = now + cooldown and leaves engaged alone.
    @Test
    void rule5AttackedSetsReadyAtAndKeepsEngagedState() {
        AttackGate engagedGate = new AttackGate();
        engagedGate.engage(5f, 2f);
        engagedGate.attacked(10f, 4f);
        assertTrue(engagedGate.engaged());
        assertEquals(14f, gate(engagedGate), EPS);

        AttackGate idleGate = new AttackGate();
        idleGate.attacked(2f, 3f);
        assertFalse(idleGate.engaged());
        assertEquals(5f, idleGate.readyAt(), EPS);

        // attacked overwrites, even when it moves readyAt backwards.
        AttackGate gate = new AttackGate();
        gate.engage(10f, 5f);
        assertEquals(15f, gate.readyAt(), EPS);
        gate.attacked(1f, 1f);
        assertEquals(2f, gate.readyAt(), EPS);
        assertTrue(gate.ready(2f));
        assertFalse(gate.ready(1.999f));
    }

    // Rule 6: negative windup or cooldown behaves as 0.
    @Test
    void rule6NegativeValuesTreatedAsZero() {
        AttackGate gate = new AttackGate();
        gate.engage(5f, -3f);
        assertTrue(gate.engaged());
        assertEquals(5f, gate.readyAt(), EPS);
        assertTrue(gate.ready(5f));
        assertFalse(gate.ready(4.999f));

        gate.attacked(7f, -2f);
        assertEquals(7f, gate.readyAt(), EPS);
        assertTrue(gate.ready(7f));

        AttackGate other = new AttackGate();
        other.attacked(0f, -10f);
        assertEquals(0f, other.readyAt(), EPS);
        assertTrue(other.ready(0f));
    }

    // Rule 7: being provoked ends a wind-up, and never a cooldown.
    @Test
    void rule7ProvokedEndsOnlyTheWindup() {
        AttackGate gate = new AttackGate();
        assertFalse(gate.provoke(1f));
        gate.engage(5f, 2f);
        assertTrue(gate.provoke(5.5f));
        assertTrue(gate.ready(5.5f));
        gate.attacked(5.5f, 1f);
        assertFalse(gate.provoke(6f));
        assertFalse(gate.ready(6f));
        gate.disengage();
        gate.engage(6f, 0f);
        assertFalse(gate.provoke(6f));
        assertEquals(6.5f, gate.readyAt(), EPS);
    }

    // Rule 8: when the clock is set back, what is left to wait stays the same.
    @Test
    void rule8TheWaitMovesWithTheClock() {
        AttackGate gate = new AttackGate();
        gate.engage(350f, 1f);
        gate.move(-350f);
        assertEquals(1f, gate.readyAt(), EPS);
        assertFalse(gate.ready(0.5f));
        assertTrue(gate.ready(1f));
    }

    private static float gate(AttackGate gate) {
        return gate.readyAt();
    }
}
