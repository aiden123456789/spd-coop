package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import spdcoop.api.TargetStep;
import spdcoop.api.TargetStep.Foe;

class TargetStepTest {
	@Test void theFirstIsTheNearestThatWay() {
		List<Foe> foes = List.of(new Foe(1, 5, 0), new Foe(2, 3, 1), new Foe(3, -1, 0));
		assertEquals(2, TargetStep.first(foes, 1, 0));
		assertEquals(3, TargetStep.first(foes, -0.4, 0));
		assertEquals(-1, TargetStep.first(foes, 0, -1));
		assertEquals(-1, TargetStep.first(foes, 0, 0));
		assertEquals(-1, TargetStep.first(List.of(), 1, 0));
	}

	@Test void allEightDirectionsFindTheirEnemy() {
		int[][] ways = {{0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}};
		List<Foe> foes = new java.util.ArrayList<>();
		for (int i = 0; i < 8; i++) foes.add(new Foe(i, 3 * ways[i][0], 3 * ways[i][1]));
		foes.add(new Foe(8, 0, 0)); // whoever is in the middle is current
		for (int i = 0; i < 8; i++) {
			assertEquals(i, TargetStep.first(foes, ways[i][0], ways[i][1]));
			assertEquals(i, TargetStep.next(foes, 8, ways[i][0], ways[i][1]));
		}
	}

	@Test void aStepStartsAtTheCurrentEnemy() {
		List<Foe> row = List.of(new Foe(1, -2, -3), new Foe(2, 0, -3), new Foe(3, 2, -3));
		assertEquals(2, TargetStep.next(row, 1, 1, 0));
		assertEquals(3, TargetStep.next(row, 2, 1, 0));
		assertEquals(1, TargetStep.next(row, 2, -1, 0));
		assertEquals(-1, TargetStep.next(row, 3, 1, 0));
		assertEquals(-1, TargetStep.next(row, 2, 0, -1));
	}

	@Test void straightAheadGoesBeforeOffToTheSide() {
		List<Foe> foes = List.of(new Foe(1, 0, 0), new Foe(2, 2, 2), new Foe(3, 3, 0));
		assertEquals(3, TargetStep.next(foes, 1, 1, 0));
		assertEquals(2, TargetStep.next(foes, 1, 1, 1));
	}

	@Test void aloneNothingChangesAndEquallyNearGoesByNumber() {
		assertEquals(-1, TargetStep.next(List.of(new Foe(4, 1, 1)), 4, 1, 1));
		List<Foe> same = List.of(new Foe(9, 2, 1), new Foe(5, 2, -1));
		assertEquals(5, TargetStep.first(same, 1, 0));
	}

	@Test void withTheCurrentOneGoneItStartsAtTheHero() {
		assertEquals(7, TargetStep.next(List.of(new Foe(7, 0, 4)), 99, 0, 1));
	}
}
