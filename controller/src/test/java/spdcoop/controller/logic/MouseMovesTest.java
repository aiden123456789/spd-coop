package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MouseMovesTest {
	@Test
	void aMouseThatIsUsedCounts() {
		MouseMoves m = new MouseMoves();
		m.pad();
		m.frame(1);
		assertFalse(m.meant(700, 300)); // where it lies is no movement
		assertFalse(m.meant(705, 300));
		assertTrue(m.meant(705, 310));
	}

	@Test
	void aBumpDoesNot() {
		MouseMoves m = new MouseMoves();
		m.pad();
		m.frame(1);
		for (int i = 0; i < 20; i++) {
			assertFalse(m.meant(100 + i % 2 * 5, 100));
			m.frame(0.3f);
		}
	}

	/** Some controllers also move the mouse. */
	@Test
	void nothingCountsWhileTheControllerIsUsed() {
		MouseMoves m = new MouseMoves();
		for (int i = 0; i < 20; i++) {
			m.pad();
			m.frame(0.02f);
			assertFalse(m.meant(100 + 50 * i, 100));
		}
	}
}
