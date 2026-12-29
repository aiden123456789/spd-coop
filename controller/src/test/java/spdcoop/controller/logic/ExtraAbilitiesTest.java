package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExtraAbilitiesTest {
	private static List<String> shown(PadMap m) { return Arrays.stream(PadAction.values()).filter(a -> a.extra() && m.shown(a)).map(a -> a.title).toList(); }

	@Test void eachOneThatIsSetAddsAnother() {
		PadMap m = new PadMap(true);
		assertEquals("Ability", PadAction.MODE.title);
		assertEquals(List.of("Extra ability (1)"), shown(m));
		m.assign(PadAction.EXTRA_1, PadAction.Kind.PRESS, 0, "b17");
		assertEquals(List.of("Extra ability (1)", "Extra ability (2)"), shown(m));
		m.assign(PadAction.EXTRA_2, PadAction.Kind.PRESS, 0, "b15");
		assertEquals(3, shown(m).size());
		m.clear(PadAction.EXTRA_1, 0);
		assertEquals(List.of("Extra ability (1)", "Extra ability (2)"), shown(m));
		PadMap again = PadMap.read(m.write(), true);
		assertEquals(List.of("b15"), again.inputs(PadAction.EXTRA_2));
		assertEquals(shown(m), shown(again));
	}

	@Test void whatBelongsToOneComesWithIt() {
		PadMap m = new PadMap(true);
		assertFalse(m.shown(PadAction.ITEM_1) || m.assign(PadAction.ITEM_1, PadAction.Kind.HOLD, 0, "b17").done());
		m.assign(PadAction.EXTRA_1, PadAction.Kind.PRESS, 0, "b17");
		assertTrue(m.shown(PadAction.ITEM_1) && m.shown(PadAction.AIM_1) && !m.shown(PadAction.ITEM_2));
		assertEquals("b17", m.input(PadAction.ITEM_1, PadAction.Kind.HOLD, 0));
		assertEquals("b17", m.input(PadAction.AIM_1, PadAction.Kind.DOUBLE, 0));
		m.clear(PadAction.EXTRA_1, 0);
		assertFalse(m.has(PadAction.ITEM_1) || m.has(PadAction.AIM_1) || m.shown(PadAction.AIM_1));
		m.assign(PadAction.EXTRA_1, PadAction.Kind.HOLD, 0, "b17"); // then its item needs another button
		assertFalse(m.has(PadAction.ITEM_1));
		assertTrue(m.shown(PadAction.ITEM_1));
	}

	@Test void theLastOneAddsNone() {
		PadMap m = new PadMap(true);
		for (int i = 0; i < PadAction.EXTRAS.size(); i++) assertTrue(m.assign(PadAction.EXTRAS.get(i), PadAction.Kind.PRESS, 0, "b" + (100 + i)).done());
		assertEquals(PadAction.EXTRAS.size(), shown(m).size());
	}

	@Test void aButtonWithoutAnythingToDoDoesNothing() {
		PadWords.Rules rules = new PadWords.Rules(false, false, false);
		assertTrue(PadWords.label(PadWords.Page.DUNGEON, "b17", new PadMap(true), true, rules).isEmpty());
	}

	@Test void itCanShareAButtonWithTheInventoryOnly() {
		PadMap m = new PadMap(true);
		m.clear(PadAction.RANGED, 0);
		assertTrue(m.assign(PadAction.EXTRA_1, PadAction.Kind.PRESS, 0, "a5+").done());
		assertEquals(List.of("a5+"), m.inputs(PadAction.BAG_RIGHT));
		m.assign(PadAction.EXTRA_1, PadAction.Kind.PRESS, 0, "b7"); // that was Search
		assertEquals(List.of("a5+"), m.inputs(PadAction.BAG_RIGHT));
	}
}
