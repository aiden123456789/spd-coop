package spdcoop.realtime.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import spdcoop.realtime.logic.TurnLog.Kind;
import spdcoop.realtime.logic.TurnLog.Turn;

class TurnLogTest {
	private final TurnLog log = new TurnLog();

	private static void turn(Turn t, float from, float until, Kind kind) {
		assertEquals(from, t.from(), 1e-3f);
		assertEquals(until, t.until(), 1e-3f);
		assertEquals(kind, t.kind());
	}

	@Test void whatWasTakenThenWhatIsNext() {
		log.add(1, 10, 11);
		log.add(1, 11, 12);
		List<Turn> all = log.between(1, 11.5f, 9, 14, 1, 0);
		assertEquals(4, all.size());
		turn(all.get(0), 10, 11, Kind.TAKEN);
		turn(all.get(1), 11, 12, Kind.TAKEN);
		turn(all.get(2), 12, 13, Kind.NEXT);
	}

	@Test void aQuickEnemyKeepsItsOwnPace() {
		log.add(1, 10, 10.5f);
		assertEquals(4, log.between(1, 10.2f, 9, 12, 1, 0).size());
	}

	@Test void whoeverWaitsLetsBeatsPass() {
		log.add(1, 10, 11);
		List<Turn> all = log.between(1, 13.4f, 12.5f, 15, 1, 0);
		turn(all.get(0), 13, 14, Kind.WAIT);
		turn(all.get(1), 14, 15, Kind.NEXT);
		assertEquals(Kind.NEXT, log.between(1, 11.05f, 10.9f, 12, 1, 0).get(1).kind(), "a moment late is not waiting");
	}

	@Test void whoeverHasDoneNothingWaitsOnTheCommonBeat() {
		List<Turn> all = log.between(9, 13.5f, 12, 15, 1, 11.25f);
		turn(all.get(0), 13.25f, 14.25f, Kind.WAIT);
		turn(all.get(1), 14.25f, 15.25f, Kind.NEXT);
	}

	@Test void theSameTurnAgainIsNoNewOne() {
		log.add(1, 10, 11);
		log.add(1, 10.02f, 11.02f);
		assertEquals(1, log.between(1, 10.5f, 9, 11, 1, 0).size());
		log.add(1, 10.5f, 11.5f); // cut short by another
		List<Turn> all = log.between(1, 10.6f, 9, 11, 1, 0);
		turn(all.get(0), 10, 10.5f, Kind.TAKEN);
		turn(all.get(1), 10.5f, 11.5f, Kind.TAKEN);
	}

	@Test void damageGoesToTheTurnItWasDealtIn() {
		log.add(1, 10, 11);
		log.hit(1, 10.02f, 4);
		log.hit(1, 10.6f, 3); // two blades
		log.hit(1, 10.96f, 9); // lands a moment before its own turn is known
		log.add(1, 11, 12);
		log.hit(2, 10.5f, 50);
		List<Turn> all = log.between(1, 11.5f, 9, 14, 1, 0);
		assertEquals(7, log.damage(1, all.get(0)));
		assertEquals(9, log.damage(1, all.get(1)));
		assertEquals(0, log.damage(1, all.get(2)), "nothing yet");
		assertEquals(0, log.damage(3, all.get(0)));
	}

	@Test void onlyWhoTookATurnLatelyFights() {
		log.add(1, 10, 11);
		assertTrue(log.fights(1, 12));
		assertFalse(log.fights(1, 20));
		assertFalse(log.fights(2, 12));
	}
}
