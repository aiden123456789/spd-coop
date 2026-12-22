package spdcoop.realtime.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FightAlarmTest {
	/** Runs {@code seconds} at 40 frames a second and counts the alarms. */
	private static int run(FightAlarm a, float seconds, boolean fighting) {
		int n = 0;
		for (int i = 0; i < Math.round(seconds * 40); i++) if (a.update(1 / 40f, fighting)) n++;
		return n;
	}

	@Test void ringsOnceForEachFight() {
		FightAlarm a = new FightAlarm(2);
		assertEquals(0, run(a, 5, false));
		assertEquals(1, run(a, 30, true));
		assertEquals(0, run(a, 1, false));
		assertEquals(0, run(a, 5, true), "round a corner and back is the same fight");
		assertEquals(0, run(a, 3, false));
		assertEquals(1, run(a, 1, true));
	}
}
