package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FreeButtonsTest {
	@Test void onlyWhatDoesNothingInTheDungeonIsFree() {
		PadMap m = new PadMap(true);
		for (PadAction a : PadAction.values()) for (String in : m.inputs(a)) assertFalse(m.free(in), a + " " + in);
		assertTrue(m.free("b17") && m.free("b15"));
		for (String no : new String[] {"b5", "a0+", "a3-", "a4-", "", "h0u"}) assertFalse(m.free(no), no);
		assertTrue(m.clear(PadAction.RANGED, 0)); // it still goes through the inventory, which is somewhere else
		assertTrue(m.free("a5+"));
		assertTrue(m.clear(PadAction.MOVE_UP, 1));
		assertTrue(m.free("b11") && !m.free("a1-"));
		m.assign(PadAction.JOURNAL, 0, "b17");
		assertFalse(m.free("b17"));
	}

	@Test void aControllerNobodyKnowsHasButtonsAndAHat() {
		PadMap m = new PadMap(false);
		assertTrue(m.free("b12"));
		assertFalse(m.free("b5") || m.free("h0u") || m.free("a4+"));
		assertTrue(m.clear(PadAction.SLOT_RIGHT, 0));
		assertTrue(m.free("b5"));
	}

	@Test void aPressCountsOnceAndAWornTriggerDoesNotFlicker() {
		PadMap m = new PadMap(true);
		m.clear(PadAction.HEAL, 0);
		FreeButtons f = new FreeButtons();
		f.update(Map.of("a4+", 0.6f, "b0", 1f), m);
		assertEquals(Set.of("a4+"), f.pressed());
		f.update(Map.of("a4+", 0.4f), m);
		assertTrue(f.pressed().isEmpty() && f.held("a4+"));
		f.update(Map.of("a4+", 0.3f), m);
		assertFalse(f.held("a4+"));
		f.update(Map.of("a4+", 1f), m);
		assertEquals(Set.of("a4+"), f.pressed());
	}

	@Test void theLayoutSaysSo() {
		PadMap m = new PadMap(true);
		m.clear(PadAction.JOURNAL, 0);
		m.clear(PadAction.MOVE_LEFT, 1);
		PadWords.Rules rules = new PadWords.Rules(false, false, false);
		assertEquals("Your item", PadWords.label(PadWords.Page.DUNGEON, "b17", m, true, rules).get(0).text());
		assertTrue(PadWords.label(PadWords.Page.INVENTORY, "b17", m, true, rules).isEmpty());
		assertTrue(PadWords.label(PadWords.Page.DUNGEON, PadArt.PAD, m, true, rules).stream().anyMatch(l -> l.text().equals("left: Your item")));
	}
}
