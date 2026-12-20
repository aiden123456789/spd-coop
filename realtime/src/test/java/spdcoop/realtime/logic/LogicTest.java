package spdcoop.realtime.logic;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LogicTest {
	private static final float E = 1e-4f;

	@Test void gate() {
		AttackGate g = new AttackGate();
		assertFalse(g.engaged()); assertEquals(0, g.readyAt(), E); assertTrue(g.ready(0));
		g.engage(1, 1); assertTrue(g.engaged()); assertEquals(2, g.readyAt(), E);
		assertFalse(g.ready(1.99f)); assertTrue(g.ready(2));
		g.engage(5, 1); assertEquals(2, g.readyAt(), E);            // already engaged
		g.attacked(2, 3); assertEquals(5, g.readyAt(), E); assertTrue(g.engaged());
		g.disengage(); assertFalse(g.engaged()); assertEquals(5, g.readyAt(), E);
		g.engage(1, 1); assertEquals(5, g.readyAt(), E);            // max keeps later time
		g.attacked(6, -4); assertEquals(6, g.readyAt(), E);         // negative -> 0
		g.disengage(); g.engage(7, -1); assertEquals(7, g.readyAt(), E);
	}

	@Test void regenExample() {
		RestRegen r = new RestRegen(2, 3);
		assertEquals(0, r.update(0, true, false, true));
		assertEquals(0, r.update(2, false, false, true));
		assertEquals(1, r.update(5, false, false, true));
		assertEquals(0, r.update(6.5f, false, false, true));
		assertEquals(1, r.update(8, false, false, true));
		assertEquals(0, r.update(8, false, false, true));          // same time twice
	}

	@Test void regenResets() {
		RestRegen r = new RestRegen(2, 3);
		assertEquals(0, r.update(4, false, false, true));          // half accrued
		assertEquals(0, r.update(4.5f, false, true, true));        // enemy resets partial
		assertEquals(0, r.update(6, false, false, true));
		assertEquals(0, r.update(7, false, false, false));         // cannot heal resets
		assertEquals(0, r.update(9, true, false, true));
		assertEquals(0, r.update(10, false, false, true));         // still not long enough
		assertEquals(1, r.update(14, false, false, true));
		RestRegen big = new RestRegen(0, 1);
		assertEquals(10, big.update(10, false, false, true));
	}

	@Test void fixedStep() {
		FixedStep f = new FixedStep(1 / 40f, 5);
		int total = 0;
		for (int i = 0; i < 40; i++) total += f.advance(1 / 40f);
		assertEquals(40, total);
		assertEquals(0, f.advance(-1)); assertEquals(0, f.advance(Float.NaN));
		assertEquals(5, f.advance(10));                              // capped, excess dropped
		assertEquals(0, f.advance(0.01f));
		assertEquals(1, f.advance(0.016f));
		assertEquals(1 / 40f, f.step(), E);
	}

	@Test void press() {
		PressBuffer p = new PressBuffer(0.25f);
		assertFalse(p.pending(0)); assertEquals(-1, p.target()); assertEquals(-2, p.take(0));
		p.press(1, 7); p.press(1.1f, 9); assertEquals(9, p.target());
		assertTrue(p.pending(1.34f)); assertFalse(p.pending(1.36f));
		assertEquals(9, p.take(1.2f)); assertEquals(-2, p.take(1.2f));
		p.press(2, -1); assertEquals(-1, p.take(2.1f));
		p.press(3, 4); assertEquals(-2, p.take(4)); assertFalse(p.pending(3));   // stale forgotten
		p.press(5, 4); p.clear(); assertFalse(p.pending(5));
		PressBuffer z = new PressBuffer(0);
		z.press(1, 3); assertTrue(z.pending(1)); assertFalse(z.pending(1.01f));
	}
}
