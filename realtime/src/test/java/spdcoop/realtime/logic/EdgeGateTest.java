package spdcoop.realtime.logic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EdgeGateTest {
	private final EdgeGate gate = new EdgeGate();

	/** Holds the key from one time to another. Returns when the question came, or -1. */
	private float hold(int cell, float from, float to) {
		for (int i = 0; from + i * 0.025f < to; i++) if (gate.tried(cell, from + i * 0.025f)) return i * 0.025f;
		return -1;
	}

	@Test void aTapOnlyStopsAtTheEdge() { assertTrue(hold(5, 1, 1.2f) < 0); }

	@Test void holdingAsksAfterHalfASecond() {
		float asked = hold(5, 1, 3);
		assertTrue(asked > 0.4f && asked < 0.65f, "" + asked);
	}

	@Test void theThirdTapAsks() {
		assertFalse(gate.tried(5, 1));
		assertFalse(gate.tried(5, 2));
		assertTrue(gate.tried(5, 3));
		assertFalse(gate.tried(5, 3.5f), "after an answer it starts again");
	}

	@Test void tapsNowAndThenNeverAsk() { for (int i = 0; i < 20; i++) assertFalse(gate.tried(5, i * 2)); }

	@Test void walkingAlongTheEdgeNeverAsks() { for (int i = 0; i < 20; i++) assertFalse(gate.tried(5 + i, i * 0.3f)); }

	@Test void aNewFloorWithAnotherClockStartsOver() {
		assertFalse(gate.tried(5, 100));
		assertFalse(gate.tried(5, 101));
		assertFalse(gate.tried(5, 0.5f));
		assertFalse(gate.tried(5, 1));
		assertTrue(gate.tried(5, 1.5f));
	}
}
