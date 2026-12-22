package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StickFilterTest {
	private static final float FRAME = 1 / 60f;
	private final StickFilter f = new StickFilter();

	private float at(float x) {
		f.update(x, 0, FRAME);
		return f.x();
	}

	@Test void aStickThatSpringsBackDoesNotGoTheOtherWay() {
		for (float x : new float[] {0.4f, 0.9f, 1, 1, 0.6f}) assertEquals(x, at(x));
		for (float x : new float[] {-0.3f, -0.7f, -0.6f, -0.2f}) assertEquals(0, at(x));
		assertEquals(0, at(0));
	}

	@Test void turningRoundOnPurposeWorks() {
		at(1);
		int frames = 0;
		while (at(-1) == 0) frames++;
		assertTrue(frames > 3 && frames <= 8, "came through after " + frames + " frames");
		assertEquals(-1, at(-1));
	}

	@Test void turningACornerIsNotHeldBack() {
		at(1);
		f.update(0.2f, 1, FRAME);
		assertEquals(1, f.y());
	}

	@Test void twoQuickFlicksTheSameWayBothCount() {
		at(1);
		assertEquals(0, at(-0.6f));
		assertEquals(0.9f, at(0.9f));
	}
}
