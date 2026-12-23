package spdcoop.realtime.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LogFadeTest {
	@Test void theChosenNumberAboveTheNewestIsSolid() {
		for (int above = LogFade.LEAST; above <= LogFade.MOST; above++) {
			for (int age = 0; age <= above; age++) assertEquals(1, LogFade.alpha(age, age, above));
			assertTrue(LogFade.alpha(above + 1, above + 1, above) < 1);
		}
	}

	@Test void olderOnesFadeAndGo() {
		for (int above = LogFade.LEAST; above <= LogFade.MOST; above++) {
			assertTrue(LogFade.alpha(above + 2, above + 2, above) < LogFade.alpha(above + 1, above + 1, above));
			assertTrue(LogFade.alpha(above + 2, above + 2, above) > 0);
			assertEquals(0, LogFade.alpha(LogFade.seen(above), above + 3, above));
		}
	}

	@Test void longMessagesDoNotFillTheScreen() {
		assertEquals(1, LogFade.alpha(0, 0, 3));
		assertEquals(0, LogFade.alpha(2, 8, 3));
	}
}
