package spdcoop.realtime.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class KeyTapsTest {
	private final KeyTaps taps = new KeyTaps();

	/** Pairs of x and y. */
	private boolean hold(int... d) {
		int[] x = new int[4], y = new int[4];
		for (int i = 0; i < d.length / 2; i++) {
			x[i] = d[2 * i];
			y[i] = d[2 * i + 1];
		}
		return taps.update(x, y);
	}

	private void way(int x, int y) {
		assertEquals(x, taps.x());
		assertEquals(y, taps.y());
	}

	@Test void aPressIsNewOnce() {
		assertTrue(hold(1, 0));
		way(1, 0);
		assertFalse(hold(1, 0));
		assertFalse(hold());
		assertTrue(hold(1, 0));
	}

	@Test void twoKeysMeanTheWayBetween() {
		hold(1, 0);
		assertTrue(hold(1, 0, 0, -1));
		way(1, -1);
		assertFalse(hold(0, -1), "letting go of one is no press");
	}

	@Test void ofTwoOppositeKeysTheNewerCounts() {
		hold(1, 0);
		assertTrue(hold(1, 0, -1, 0));
		way(-1, 0);
	}

	@Test void aTapNobodyActedOnIsMissedOnce() {
		hold(0, 1);
		assertFalse(taps.missed());
		hold();
		assertTrue(taps.missed());
		assertFalse(taps.missed());
		hold(0, 1);
		taps.served();
		hold();
		assertFalse(taps.missed());
	}
}
