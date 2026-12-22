package spdcoop.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StepHoldTest {
	private final StepHold hold = new StepHold();

	@Test void nothingWaitsBeforeTheFirstStep() { assertFalse(hold.waiting(0)); }

	@Test void aTapIsOneStep() {
		hold.trip(0.02f);
		hold.asked(1);
		assertTrue(hold.waiting(1.02f));
		hold.stepped(1.03f, 0.15f); // the answer comes long before the finger leaves the key
		assertTrue(hold.waiting(1.1f));
	}

	@Test void aHeldKeyAsksJustBeforeTheStepEnds() {
		hold.trip(0.02f);
		hold.stepped(1, 0.15f);
		assertFalse(hold.waiting(1.11f));
	}

	@Test void aFarAwayHostIsAskedEarlierButNeverBeforeItAnswered() {
		hold.trip(0.3f);
		hold.asked(1);
		assertTrue(hold.waiting(1.3f));
		hold.stepped(1.3f, 0.15f);
		assertFalse(hold.waiting(1.3f));
	}

	@Test void aLostAnswerDoesNotStopTheHero() {
		hold.asked(1);
		assertFalse(hold.waiting(1.2f));
	}
}
