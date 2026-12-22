package spdcoop.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class WatchListTest {
	private static final List<Integer> THREE = List.of(4, 9, 2);

	@Test void goesRoundBothWays() {
		assertEquals(9, WatchList.next(THREE, 4, 1));
		assertEquals(4, WatchList.next(THREE, 2, 1));
		assertEquals(2, WatchList.next(THREE, 4, -1));
	}

	@Test void startsAtAnEnd() {
		assertEquals(4, WatchList.next(THREE, -1, 1));
		assertEquals(2, WatchList.next(THREE, -1, -1));
		assertEquals(4, WatchList.next(THREE, 77, 1)); // who was watched is gone
	}

	@Test void oneOrNobody() {
		assertEquals(5, WatchList.next(List.of(5), 5, 1));
		assertEquals(-1, WatchList.next(List.of(), 5, 1));
	}
}
