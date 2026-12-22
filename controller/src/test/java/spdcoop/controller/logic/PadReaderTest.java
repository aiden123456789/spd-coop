package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class PadReaderTest {
	private final PadMap map = new PadMap(true);
	private final PadReader r = new PadReader();

	@Test void aPressGoesDownOnceAndUpOnce() {
		r.update(Map.of("b0", 1f), map, 0.02f);
		assertTrue(r.pressed(PadAction.SELECT) && r.held(PadAction.SELECT));
		r.update(Map.of("b0", 1f), map, 0.02f);
		assertTrue(!r.pressed(PadAction.SELECT) && r.held(PadAction.SELECT));
		r.update(Map.of(), map, 0.02f);
		assertTrue(r.released(PadAction.SELECT) && !r.held(PadAction.SELECT));
		r.update(Map.of(), map, 0.02f);
		assertFalse(r.released(PadAction.SELECT));
	}

	@Test void aTriggerDoesNotFlicker() {
		int presses = 0;
		for (float v : new float[] {0.4f, 0.51f, 0.45f, 0.52f, 0.4f, 0.51f}) {
			r.update(Map.of("a4+", v), map, 0.02f);
			if (r.pressed(PadAction.BAG_LEFT)) presses++;
		}
		assertEquals(1, presses);
	}

	@Test void sticksAndButtonsBothMove() {
		r.update(Map.of("a0-", 0.7f, "a1+", 0.3f), map, 0.02f);
		assertEquals(-0.7f, r.axis(PadAction.MOVE_LEFT, PadAction.MOVE_RIGHT), 1e-4f);
		assertEquals(0.3f, r.axis(PadAction.MOVE_UP, PadAction.MOVE_DOWN), 1e-4f);
		r.update(Map.of("b14", 1f), map, 0.02f);
		assertEquals(1, r.axis(PadAction.MOVE_LEFT, PadAction.MOVE_RIGHT), 1e-4f);
	}

	@Test void aHeldDirectionRepeatsInMenus() {
		int steps = 0;
		for (int i = 0; i < 60; i++) {
			r.update(Map.of("b12", 1f), map, 1 / 60f);
			steps += r.step(PadAction.MOVE_UP, PadAction.MOVE_DOWN);
		}
		assertTrue(steps >= 6 && steps <= 8, "steps " + steps);
	}

	@Test void slotsGoRound() {
		boolean[] all = {true, true, true, true, true, true}, swapped = {false, false, false, true, true, true};
		assertEquals(0, SlotWalk.next(all, -1, -1, 1));
		assertEquals(5, SlotWalk.next(all, -1, -1, -1));
		assertEquals(1, SlotWalk.next(all, 0, 0, 1));
		assertEquals(5, SlotWalk.next(all, 0, 0, -1));
		assertEquals(2, SlotWalk.next(all, -1, 2, 1));
		assertEquals(3, SlotWalk.next(swapped, 5, 5, 1));
		assertEquals(3, SlotWalk.next(swapped, -1, 1, 1));
		assertEquals(-1, SlotWalk.next(new boolean[6], -1, 2, 1));
	}

	@Test void namesFitTheController() {
		assertEquals("A", PadNames.of("b0", PadNames.Family.XBOX, true));
		assertEquals("Cross", PadNames.of("b0", PadNames.Family.PS5, true));
		assertEquals("Create", PadNames.of("b4", PadNames.Family.PS5, true));
		assertEquals("Share", PadNames.of("b4", PadNames.Family.PS4, true));
		assertEquals("B", PadNames.of("b0", PadNames.Family.NINTENDO, true));
		assertEquals("RT", PadNames.of("a5+", PadNames.Family.XBOX, true));
		assertEquals("ZR", PadNames.of("a5+", PadNames.Family.NINTENDO, true));
		assertEquals("L stick up", PadNames.of("a1-", PadNames.Family.XBOX, true));
		assertEquals("Button 1", PadNames.of("b0", PadNames.Family.XBOX, false));
		assertEquals("Axis 2-", PadNames.of("a1-", PadNames.Family.XBOX, false));
	}

	@Test void theControllerIsRecognised() {
		assertEquals(PadNames.Family.PS5, PadNames.detect(6, 6, 0x54C, "DualSense Wireless Controller", 5));
		assertEquals(PadNames.Family.XBOX, PadNames.detect(3, 3, 0x45E, "Xbox Series X Controller", 1));
		assertEquals(PadNames.Family.NINTENDO, PadNames.detect(7, 7, 0x57E, "Nintendo Switch Pro Controller", 2));
		assertEquals(PadNames.Family.PS4, PadNames.detect(1, 5, 0x54C, "Wireless Controller", 0)); // only the device itself says so
		assertEquals(PadNames.Family.PS4, PadNames.detect(1, 1, 0x54C, "Wireless Controller", 0));
		assertEquals(PadNames.Family.PS5, PadNames.detect(1, 1, 0, "PS5 Controller", 0));
		assertEquals(PadNames.Family.XBOX, PadNames.detect(1, 0, 0x45E, null, 1));
		assertEquals(PadNames.Family.XBOX_360, PadNames.detect(1, 1, 0x2DC8, "8BitDo Ultimate", 1));
		assertEquals(PadNames.Family.NINTENDO, PadNames.detect(1, 1, 0x2DC8, "8BitDo SN30", 2));
	}

	@Test void everyButtonHasAPicture() {
		PadMap map = new PadMap(true), other = new PadMap(false);
		for (PadNames.Family f : PadNames.Family.values()) {
			for (int b = 0; b < 26; b++) picture("b" + b, f, true);
			for (PadAction a : PadAction.values()) {
				for (String i : map.inputs(a)) picture(i, f, true);
				for (String i : other.inputs(a)) picture(i, f, false);
			}
		}
	}

	private static void picture(String input, PadNames.Family f, boolean known) {
		int[][] g = GlyphArt.draw(input, f, known);
		assertEquals(GlyphArt.HEIGHT, g.length);
		assertTrue(g[0].length >= 9 && g[0].length <= 40, input + " is " + g[0].length + " wide");
	}
}
