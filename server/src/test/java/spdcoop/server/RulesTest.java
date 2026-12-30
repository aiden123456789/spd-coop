package spdcoop.server;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class RulesTest {
	@Test void whatIsWrittenIsReadAgain() {
		for (int i = 0; i < 12; i++) {
			Rules r = new Rules((i & 1) > 0, Rules.Bosses.values()[i / 4], (i & 2) > 0);
			assertEquals(r, Rules.parse(r.toString()));
		}
	}

	@Test void whatMakesNoSenseStaysAsUsual() {
		for (String text : new String[] {null, "", "bosses", "bosses=two", "masks=each", "rewards=each", "=,=,", "x=y"}) assertEquals(Rules.USUAL, Rules.parse(text));
		assertEquals(Rules.Bosses.PARTY, Rules.parse("nonsense, Bosses=Party").bosses());
	}

	/** The loader cannot see this class and writes the same by itself; its own test holds that text. */
	@Test void theUsualRulesAreWhatTheLoaderWrites() {
		assertEquals("respawns=fast,bosses=normal,public=no", Rules.USUAL.toString());
		assertEquals(List.of(), Rules.USUAL.words());
	}

	@Test void aBossIsWorthMoreForEachHero() {
		assertEquals(1f, BossHealth.times(Rules.Bosses.NORMAL, 5));
		assertEquals(1f, BossHealth.times(Rules.Bosses.PARTY, 0));
		assertEquals(1f, BossHealth.times(Rules.Bosses.PARTY, 1));
		assertEquals(1.5f, BossHealth.times(Rules.Bosses.PARTY, 2));
		assertEquals(3f, BossHealth.times(Rules.Bosses.PARTY, 5));
		assertEquals(3f, BossHealth.times(Rules.Bosses.PARTY, 9));
		assertEquals(1f, BossHealth.times(Rules.Bosses.DOUBLE, 1));
		assertEquals(2f, BossHealth.times(Rules.Bosses.DOUBLE, 2));
		assertEquals(5f, BossHealth.times(Rules.Bosses.DOUBLE, 5));
	}
}
