package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class NextSlotTest {
	@Test
	void theSameItemComesBeforeOneOfItsKind() { assertEquals(4, NextSlot.after(1, 6, i -> i == 4, i -> i == 2 || i == 4)); }

	@Test
	void theNearestToTheRightComesFirst() {
		assertEquals(3, NextSlot.after(2, 6, i -> false, i -> i == 0 || i == 3 || i == 5));
		assertEquals(0, NextSlot.after(5, 6, i -> false, i -> i == 0 || i == 3));
	}

	@Test
	void neverTheSlotItself() { assertEquals(-1, NextSlot.after(2, 6, i -> i == 2, i -> i == 2)); }

	@Test
	void slotsThatAreNotShownDoNotCount() { assertEquals(-1, NextSlot.after(2, 6, i -> false, i -> i == 7)); }
}
