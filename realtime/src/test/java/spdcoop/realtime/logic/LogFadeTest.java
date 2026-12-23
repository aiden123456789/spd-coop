package spdcoop.realtime.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LogFadeTest {
	@Test void theNewestThreeAreSolid() {
		for (int age = 0; age < 3; age++) assertEquals(1, LogFade.alpha(age, age));
	}

	@Test void olderOnesFadeAndGo() {
		assertTrue(LogFade.alpha(3, 3) < 1);
		assertTrue(LogFade.alpha(4, 4) < LogFade.alpha(3, 3));
		assertEquals(0, LogFade.alpha(LogFade.MOST, 5));
	}

	@Test void longMessagesDoNotFillTheScreen() {
		assertEquals(1, LogFade.alpha(0, 0));
		assertEquals(0, LogFade.alpha(2, 8));
	}
}
