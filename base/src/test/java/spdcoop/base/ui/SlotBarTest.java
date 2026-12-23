package spdcoop.base.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SlotBarTest {
	private static int rows(int count, int usual, float room, boolean oneRow) { return SlotBar.rows(count, SlotBar.columns(count, usual, room, oneRow)); }

	@Test
	void stackedIsSixToARow() {
		assertEquals(6, SlotBar.columns(12, 6, 900, false));
		assertEquals(2, rows(12, 6, 900, false));
		assertEquals(2, rows(7, 6, 900, false));
	}

	@Test
	void longIsOneRowWhereItFits() {
		assertEquals(1, rows(12, 6, 219, true));
		assertEquals(2, rows(12, 6, 218, true));
		assertEquals(9, SlotBar.columns(9, 6, 900, true));
	}

	/** Never fewer in a row than the game itself shows there. */
	@Test
	void aNarrowScreenGetsMoreRows() {
		assertEquals(4, SlotBar.columns(12, 4, 71, true));
		assertEquals(3, rows(12, 4, 71, false));
	}
}
