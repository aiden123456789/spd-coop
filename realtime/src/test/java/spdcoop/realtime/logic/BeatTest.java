package spdcoop.realtime.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BeatTest {
	@Test void wholeTurnsEndOnABeat() {
		assertEquals(6, new Beat().end(5, 1));
		assertEquals(6, new Beat().end(5.2f, 1));
		assertEquals(7, new Beat().end(5.7f, 1));
		assertEquals(8, new Beat().end(5.1f, 3));
	}

	@Test void quickOnesUsePartsOfABeat() {
		assertEquals(5.5f, new Beat().end(5.03f, 0.5f), 1e-4f);
		assertEquals(5.25f, new Beat().end(5, 0.25f), 1e-4f);
		assertEquals(5.3333f, new Beat().end(5.02f, 0.3333f), 1e-3f);
	}

	@Test void aFreeHeroActsRightAfterABeatOrTheirOwnTurn() {
		assertTrue(Beat.open(5.1f, 0));
		assertFalse(Beat.open(5.5f, 0));
		assertTrue(Beat.open(5.55f, 5.5f));
		assertEquals(6, Beat.next(5.5f));
		assertEquals(0, Beat.phase(5.9999f));
		assertEquals(7, Beat.next(5.9999f));
	}

	@Test void oddSpeedsStayOnTheBeatAndKeepTheirAverage() {
		for (float turns : new float[] {1.04f, 1.2f, 1.44f, 0.83f, 0.6f, 6.19f}) {
			Beat b = new Beat();
			float now = 3;
			for (int i = 0; i < 1000; i++) {
				now = b.end(now, turns);
				assertEquals(0, now * 2 - Math.round(now * 2), 1e-3f);
			}
			assertEquals(turns, (now - 3) / 1000, 0.01f);
		}
	}
}
