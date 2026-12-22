package spdcoop.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AllowanceTest {
	@Test
	void someAtOnceAndThenSteadily() {
		Allowance a = new Allowance(5, 2, 1000);
		for (int i = 0; i < 5; i++) assertTrue(a.take(1000));
		assertFalse(a.take(1000));
		assertFalse(a.take(1400));
		assertTrue(a.take(1500));
		assertFalse(a.take(1500));
		int n = 0;
		for (long t = 1500; t <= 11_500; t += 25) if (a.take(t)) n++;
		assertEquals(20, n, 1);
	}

	@Test
	void waitingDoesNotSaveUpMore() {
		Allowance a = new Allowance(3, 1, 0);
		for (int i = 0; i < 3; i++) assertTrue(a.take(1_000_000));
		assertFalse(a.take(1_000_000));
	}

	@Test
	void aClockThatGoesBackGivesNothing() {
		Allowance a = new Allowance(1, 1, 5000);
		assertTrue(a.take(5000));
		assertFalse(a.take(1000));
	}
}
