package spdcoop.realtime.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TurnLogTest {
	private final TurnLog log = new TurnLog();

	@Test void theLastTurnCounts() {
		assertEquals(0, log.end(1));
		log.add(1, 10, 11);
		log.add(1, 11, 12);
		log.add(1, 9, 10); // old news
		assertEquals(12, log.end(1));
		log.clear();
		assertEquals(0, log.end(1));
	}

	@Test void theSameTurnAgainOnlyCorrectsIt() {
		log.add(1, 10, 11);
		log.add(1, 10.02f, 11.02f);
		assertEquals(11.02f, log.end(1), 1e-3f);
		log.add(1, 10.5f, 10.8f); // cut short by another
		assertEquals(10.8f, log.end(1), 1e-3f);
	}

	@Test void onlyWhoTookATurnLatelyFights() {
		log.add(1, 10, 11);
		assertTrue(log.fights(1, 12));
		assertFalse(log.fights(1, 20));
		assertFalse(log.fights(2, 12));
	}
}
