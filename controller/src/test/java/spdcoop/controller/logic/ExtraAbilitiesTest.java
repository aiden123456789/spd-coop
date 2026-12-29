package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExtraAbilitiesTest {
	private static List<String> shown(PadMap m) { return Arrays.stream(PadAction.values()).filter(a -> a.extra() && m.shown(a)).map(a -> a.title).toList(); }

	@Test void eachOneThatIsSetAddsAnother() {
		PadMap m = new PadMap(true);
		assertEquals("Ability", PadAction.MODE.title);
		assertEquals(PadAction.MODE.ordinal() + 1, PadAction.EXTRA_1.ordinal());
		assertEquals(List.of("Extra ability (1)"), shown(m));
		m.assign(PadAction.EXTRA_1, 0, "b17");
		assertEquals(List.of("Extra ability (1)", "Extra ability (2)"), shown(m));
		m.assign(PadAction.EXTRA_2, 0, "b15");
		assertEquals(3, shown(m).size());
		m.clear(PadAction.EXTRA_1, 0);
		assertEquals(List.of("Extra ability (1)", "Extra ability (2)"), shown(m));
		PadMap again = PadMap.read(m.write(), true);
		assertEquals(List.of("b15"), again.inputs(PadAction.EXTRA_2));
		assertEquals(shown(m), shown(again));
	}

	@Test void theLastOneAddsNone() {
		PadMap m = new PadMap(true);
		for (int i = 0; i < PadAction.EXTRAS.size(); i++) assertTrue(m.assign(PadAction.EXTRAS.get(i), 0, "b" + (100 + i)).done());
		assertEquals(PadAction.EXTRAS.size(), shown(m).size());
	}

	@Test void aButtonWithoutAnythingToDoDoesNothing() {
		PadWords.Rules rules = new PadWords.Rules(false, false, false);
		assertTrue(PadWords.label(PadWords.Page.DUNGEON, "b17", new PadMap(true), true, rules).isEmpty());
	}

	@Test void itCanShareAButtonWithTheInventoryOnly() {
		PadMap m = new PadMap(true);
		m.clear(PadAction.RANGED, 0);
		assertTrue(m.assign(PadAction.EXTRA_1, 0, "a5+").done());
		assertEquals(List.of("a5+"), m.inputs(PadAction.BAG_RIGHT));
		m.assign(PadAction.EXTRA_1, 0, "b7"); // that was Search
		assertEquals(List.of("a5+"), m.inputs(PadAction.BAG_RIGHT));
	}
}
