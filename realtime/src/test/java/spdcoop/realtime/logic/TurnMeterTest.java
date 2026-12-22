package spdcoop.realtime.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TurnMeterTest {
	@Test void fillsOverOneTurn() {
		TurnMeter m = new TurnMeter();
		assertEquals(1, m.progress(5));
		m.begin(5, 0.75f);
		assertEquals(0, m.progress(5));
		assertEquals(0.5f, m.progress(5.375f), 1e-3f);
		assertEquals(1, m.progress(5.75f));
	}

	@Test void waitingForASwingIsNotANewTurn() {
		TurnMeter m = new TurnMeter();
		m.begin(0, 0.75f);
		m.begin(0.25f, 0.5f);
		assertEquals(1 / 3f, m.progress(0.25f), 1e-3f);
		m.begin(0.75f, 0.75f);
		assertEquals(0, m.progress(0.75f), 1e-3f);
	}

	@Test void theBeatGoesOnAfterATurn() {
		TurnMeter m = new TurnMeter();
		m.begin(1, 0.75f);
		assertEquals(0.5f, m.beat(1.375f, 0.75f), 1e-3f);
		assertEquals(0, m.beat(1.75f, 0.75f), 1e-3f);
		assertEquals(1 / 3f, m.beat(2, 0.75f), 1e-3f);
		assertEquals(1 / 3f, m.beat(2.75f, 0.75f), 1e-3f);
		m.begin(2.75f, 0.5f);
		assertEquals(0, m.beat(2.75f, 0.75f), 1e-3f);
	}
}
