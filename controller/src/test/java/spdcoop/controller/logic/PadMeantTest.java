package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import spdcoop.controller.logic.PadNames.Family;

class PadMeantTest {
	private static String of(PadMap m, boolean known, String button) { return PadMeant.of(m, known, Family.XBOX, button); }

	@Test
	void everythingIsItselfToBeginWith() {
		for (boolean known : new boolean[] {true, false}) for (String b : new String[] {"b0", "b1", "b3", "b6", "b9", "b13", "a0-"}) assertEquals(b, of(new PadMap(known), known, b));
	}

	/** A player had to swap A and B, and they were the other way round again where players join. */
	@Test
	void swappedButtonsStaySwapped() {
		for (boolean known : new boolean[] {true, false}) {
			PadMap m = new PadMap(known);
			m.assign(PadAction.SELECT, PadAction.Kind.PRESS, 0, "b1");
			assertEquals("b0", of(m, known, "b1"));
			assertEquals("b1", of(m, known, "b0"));
			assertEquals("b1", PadMeant.button(m, known, Family.XBOX, "b0"));
			assertEquals("b0", PadMeant.button(m, known, Family.XBOX, "b1"));
			assertEquals("b6", PadMeant.button(m, known, Family.XBOX, "b6"));
		}
	}

	@Test
	void whatIsNoLongerSelectDoesNotSelect() {
		PadMap m = new PadMap(true);
		m.assign(PadAction.SELECT, PadAction.Kind.PRESS, 0, "b3");
		assertEquals("b0", of(m, true, "b3"));
		assertEquals("", of(m, true, "b0"));
		m.assign(PadAction.SELECT, PadAction.Kind.PRESS, 1, "b0");
		assertEquals("b0", of(m, true, "b0"));
	}

	/** On an unknown one from Nintendo the numbers go by what is printed. */
	@Test
	void anUnknownNintendoSelectsWithItsSelectButton() {
		PadMap m = new PadMap(false);
		String select = PadWords.plain(m.input(PadAction.SELECT, 0), false, Family.NINTENDO);
		assertEquals("b0", PadMeant.of(m, false, Family.NINTENDO, select));
	}
}
