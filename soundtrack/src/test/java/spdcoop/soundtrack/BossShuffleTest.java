package spdcoop.soundtrack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class BossShuffleTest {
	private String written = "";
	private final Random random = new Random(3);

	/** As after another start of the game: all it knows is what was written down. */
	private Clip next(String fight) { return new BossShuffle(() -> written, s -> written = s, random).next(fight); }

	@Test void everyMusicIsHeardBeforeItBeginsAgain() {
		int n = Clip.BOSSES.size();
		List<Clip> heard = new ArrayList<>();
		for (int i = 0; i < 4 * n; i++) heard.add(next("boss " + i));
		assertEquals(EnumSet.copyOf(Clip.BOSSES), EnumSet.copyOf(heard.subList(0, n)));
		for (int i = n; i < heard.size(); i++) assertEquals(heard.get(i - n), heard.get(i));
	}

	@Test void theSameBossKeepsItsMusic() {
		Clip first = next("5");
		assertEquals(first, next("5"));
		assertEquals(first, next("5"));
		assertFalse(first == next("10"));
	}

	@Test void whatIsNewComesFirst() {
		written = "5|GONE,BOSS,BOSS_3";
		assertEquals(Clip.BOSS_2, next("10"));
		assertEquals(Clip.BOSS, next("15"));
		assertEquals(Clip.BOSS_3, next("20"));
		written = "nonsense";
		assertTrue(Clip.BOSSES.contains(next("5")));
	}

	@Test void eitherCanBeTheFirst() {
		EnumSet<Clip> first = EnumSet.noneOf(Clip.class);
		for (int i = 0; i < 50; i++) {
			written = "";
			first.add(next("5"));
		}
		assertEquals(EnumSet.copyOf(Clip.BOSSES), first);
	}
}
