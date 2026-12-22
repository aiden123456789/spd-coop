package spdcoop.realtime.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HealChoiceTest {
	@Test void theSmallestThatIsEnough() { assertEquals(1, HealChoice.pick(new int[] {90, 40, 60}, 35)); }
	@Test void theLargestWhenNoneIsEnough() { assertEquals(2, HealChoice.pick(new int[] {10, 40, 60}, 80)); }
	@Test void whatDoesNotHealIsNoChoice() {
		assertEquals(-1, HealChoice.pick(new int[] {0, 0}, 10));
		assertEquals(-1, HealChoice.pick(new int[] {}, 10));
		assertEquals(1, HealChoice.pick(new int[] {0, 5}, 10));
	}
}
