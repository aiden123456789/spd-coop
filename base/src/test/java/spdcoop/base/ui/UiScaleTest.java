package spdcoop.base.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class UiScaleTest {
	@Test void halfAScreenHasAChoiceToo() {
		assertEquals(5, UiScale.most(1920, 1080, true));
		assertEquals(3, UiScale.most(1920, 540, true), "the upper half");
		assertEquals(3, UiScale.most(1280, 720, true));
		assertEquals(3, UiScale.most(1920, 540, false));
		assertEquals(4, UiScale.most(960, 1080, false), "one side");
		assertEquals(2, UiScale.most(720, 400, true), "the smallest window");
	}
}
