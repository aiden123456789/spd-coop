package spdcoop.realtime.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class KeyLabelTest {
	@Test void namesFitTheCorner() {
		assertEquals("1", KeyLabel.of("1"));
		assertEquals("4", KeyLabel.of("Numpad 4"));
		assertEquals("M5", KeyLabel.of("Mouse 5"));
		assertEquals("F12", KeyLabel.of("F12"));
		assertEquals("Spa", KeyLabel.of("Space"));
		assertEquals("", KeyLabel.of("None"));
		assertEquals("", KeyLabel.of(null));
	}
}
