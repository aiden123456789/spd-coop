package spdcoop.realtime.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BeatTest {
	@Test void wholeTurnsEndOnABeat() {
		assertEquals(6, Beat.end(5, 1));
		assertEquals(6, Beat.end(5.2f, 1));
		assertEquals(7, Beat.end(5.7f, 1));
		assertEquals(8, Beat.end(5.1f, 3));
	}

	@Test void quickOnesUsePartsOfABeat() {
		assertEquals(5.5f, Beat.end(5.03f, 0.5f), 1e-4f);
		assertEquals(5.25f, Beat.end(5, 0.25f), 1e-4f);
		assertEquals(5.3333f, Beat.end(5.02f, 0.3333f), 1e-3f);
		assertEquals(5.83f, Beat.end(5, 0.83f), 1e-4f);
	}

	@Test void aFreeHeroActsRightAfterABeatOrTheirOwnTurn() {
		assertTrue(Beat.open(5.1f, 0));
		assertFalse(Beat.open(5.5f, 0));
		assertTrue(Beat.open(5.55f, 5.5f));
		assertEquals(6, Beat.next(5.5f));
		assertEquals(0, Beat.phase(5.9999f));
		assertEquals(7, Beat.next(5.9999f));
	}
}
