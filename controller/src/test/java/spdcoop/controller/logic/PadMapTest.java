package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class PadMapTest {
	private static void sound(PadMap m, String what) {
		for (PadAction a : PadAction.values()) {
			assertTrue(m.inputs(a).size() <= PadAction.INPUTS, what + ": too many for " + a);
			assertTrue(!a.essential() || !m.inputs(a).isEmpty(), what + ": nothing left for " + a);
			for (PadAction b : PadAction.values())
				if (a != b && !a.shares(b)) for (String i : m.inputs(a)) assertFalse(m.inputs(b).contains(i), what + ": " + i + " does " + a + " and " + b);
		}
	}

	@Test void theDefaultsWork() {
		sound(new PadMap(true), "gamepad");
		sound(new PadMap(false), "other");
	}

	@Test void aTakenButtonTradesPlaces() {
		PadMap m = new PadMap(true);
		PadMap.Change c = m.assign(PadAction.SELECT, 0, "b1");
		assertTrue(c.done());
		assertEquals(PadAction.BACK, c.from());
		assertEquals(List.of("b1"), m.inputs(PadAction.SELECT));
		assertEquals(List.of("b0"), m.inputs(PadAction.BACK));
	}

	@Test void bagsAndEnemiesCanShareAButton() {
		PadMap m = new PadMap(true);
		assertTrue(m.assign(PadAction.BAG_LEFT, 0, "b9").done());
		assertEquals(List.of("a4+"), m.inputs(PadAction.HEAL));
	}

	@Test void theQuickSlotButtonIsAlsoAttackAndTheQuickMenuHasNone() {
		for (boolean known : new boolean[] {true, false}) {
			assertEquals(List.of("b2"), new PadMap(known).inputs(PadAction.QUICKSWAP));
			assertEquals(List.of("b2"), new PadMap(known).inputs(PadAction.ATTACK));
			assertEquals(List.of(), new PadMap(known).inputs(PadAction.QUICK));
		}
		PadMap g = new PadMap(true);
		assertTrue(g.assign(PadAction.MODE, 0, "b2").done());
		assertEquals(List.of(), PadMap.read(g.write().replaceAll(";QUICKSWAP=[^;]*", ""), true).inputs(PadAction.QUICKSWAP));
	}

	/** As every version before this one wrote it. */
	private static String old(PadMap m) { return m.write().replace("version=3;", ""); }

	@Test void anOlderMapGetsTheNewButtonsWhereItStillHadTheOldOnes() {
		String usual = old(new PadMap(true)).replace(";QUICK=;", ";QUICK=b17;").replace("QUICKSWAP=b2", "QUICKSWAP=b18");
		PadMap m = PadMap.read(usual, true);
		assertEquals(List.of(), m.inputs(PadAction.QUICK));
		assertEquals(List.of("b2"), m.inputs(PadAction.QUICKSWAP));
		assertEquals(new PadMap(true).write(), m.write());
		assertEquals(List.of("b2"), PadMap.read(old(new PadMap(false)).replace("QUICKSWAP=b2", "QUICKSWAP="), false).inputs(PadAction.QUICKSWAP));
	}

	@Test void anOlderMapKeepsWhatThePlayerChose() {
		String chosen = old(new PadMap(true)).replace(";QUICK=;", ";QUICK=b5;").replace("QUICKSWAP=b2", "QUICKSWAP=b18").replace("ABILITY=", "ABILITY=b2").replace("ATTACK=b2", "ATTACK=b17");
		PadMap m = PadMap.read(chosen, true);
		assertEquals(List.of("b5"), m.inputs(PadAction.QUICK));
		assertEquals(List.of("b17"), m.inputs(PadAction.ATTACK));
		assertEquals(List.of("b18"), m.inputs(PadAction.QUICKSWAP)); // X is taken
		sound(m, "an older map with its own buttons");
	}

	/** As the version before the ranged button wrote it. */
	private static String second(PadMap m) {
		return m.write().replace("version=3", "version=2").replaceAll(";RANGED=[^;]*", "").replaceAll(";TARGET_LEFT=[^;]*", ";TARGET_LEFT=b18").replaceAll(";TARGET_RIGHT=[^;]*", ";TARGET_RIGHT=a5+");
	}

	@Test void theRangedButtonTakesItsTriggerFromNextEnemy() {
		PadMap m = PadMap.read(second(new PadMap(true)), true);
		assertEquals(new PadMap(true).write(), m.write());
		assertEquals(List.of("a5+"), m.inputs(PadAction.RANGED));
		assertEquals(List.of("b18"), m.inputs(PadAction.TARGET_RIGHT));
		assertEquals(List.of(), m.inputs(PadAction.TARGET_LEFT));
		String other = new PadMap(false).write().replace("version=3", "version=2").replaceAll(";RANGED=[^;]*", "").replace("TARGET_RIGHT=", "TARGET_RIGHT=b7");
		assertEquals(new PadMap(false).write(), PadMap.read(other, false).write());
	}

	@Test void theRangedButtonLeavesWhatThePlayerSet() {
		PadMap moved = PadMap.read(second(new PadMap(true)).replace("TARGET_RIGHT=a5+", "TARGET_RIGHT=b17").replace("BAG_RIGHT=a5+", "BAG_RIGHT=b5").replace("ABILITY=", "ABILITY=a5+"), true);
		assertEquals(List.of("a5+"), moved.inputs(PadAction.ABILITY));
		assertEquals(List.of("b17"), moved.inputs(PadAction.TARGET_RIGHT));
		assertEquals(List.of("b18"), moved.inputs(PadAction.TARGET_LEFT));
		assertEquals(List.of(), moved.inputs(PadAction.RANGED));
		sound(moved, "a trigger that was given away");
		PadMap left = PadMap.read(second(new PadMap(true)).replace("TARGET_LEFT=b18", "TARGET_LEFT=b17"), true);
		assertEquals(List.of("b17"), left.inputs(PadAction.TARGET_LEFT));
		assertEquals(List.of("a5+"), left.inputs(PadAction.RANGED));
		sound(left, "another button for the previous enemy");
	}

	@Test void theQuickMenuCanHaveItsOldButtonBack() {
		PadMap m = new PadMap(true);
		assertTrue(m.assign(PadAction.QUICK, 0, "b17").done());
		assertEquals(List.of("b17"), PadMap.read(m.write(), true).inputs(PadAction.QUICK));
	}

	/** Whoever changed their buttons before healing had one keeps every button where it was. */
	@Test void healingTakesNoButtonFromAnOlderMap() {
		String older = new PadMap(true).write().replaceAll(";HEAL=[^;]*", "").replace("TARGET_LEFT=", "TARGET_LEFT=a4+");
		PadMap m = PadMap.read(older, true);
		assertEquals(List.of("a4+"), m.inputs(PadAction.TARGET_LEFT));
		assertEquals(List.of(), m.inputs(PadAction.HEAL));
		sound(m, "after reading an older map");
	}

	@Test void theLastSelectCannotBeTakenAway() {
		PadMap m = new PadMap(true);
		assertFalse(m.assign(PadAction.ABILITY, 0, "b0").done());
		assertFalse(m.clear(PadAction.SELECT, 0));
		assertTrue(m.clear(PadAction.ATTACK, 0));
		assertEquals(List.of(), m.inputs(PadAction.ATTACK));
	}

	@Test void whateverIsAssignedItStaysSoundAndCanBeReadBack() {
		Random r = new Random(7);
		for (int run = 0; run < 300; run++) {
			boolean known = r.nextBoolean();
			PadMap m = new PadMap(known);
			for (int i = 0; i < 60; i++) {
				PadAction a = PadAction.values()[r.nextInt(PadAction.values().length)];
				String in = switch (r.nextInt(3)) {
					case 0 -> "a" + r.nextInt(6) + (r.nextBoolean() ? "+" : "-");
					case 1 -> "h0" + "udlr".charAt(r.nextInt(4));
					default -> "b" + r.nextInt(16);
				};
				if (r.nextInt(5) == 0) m.clear(a, r.nextInt(2));
				else if (m.assign(a, r.nextInt(2), in).done()) assertTrue(m.inputs(a).contains(in), a + " did not get " + in);
				sound(m, "run " + run + " step " + i);
				assertEquals(m.write(), PadMap.read(m.write(), known).write());
			}
		}
	}

	@Test void aNewActionDoesNotTakeAButtonThePlayerHasUsed() {
		String old = new PadMap(true).write().replaceAll(";(QUICK|HERO|SEARCH)=[^;]*", "").replace("ABILITY=", "ABILITY=b7");
		PadMap m = PadMap.read(old, true);
		sound(m, "an older map");
		assertEquals(List.of("b7"), m.inputs(PadAction.ABILITY));
		assertEquals(List.of("b16"), m.inputs(PadAction.SEARCH));
		assertEquals(List.of("b4", "b19"), m.inputs(PadAction.HERO));
	}

	@Test void badTextFallsBackToTheDefaults() {
		String fresh = new PadMap(true).write();
		for (String s : new String[] {null, "", "junk", "WAIT=b7;EXAMINE=b4", "SELECT=", "SELECT=zz", "NOPE=b1;=;;", "SELECT=b999999"}) assertEquals(fresh, PadMap.read(s, true).write(), "" + s);
		assertEquals(List.of("b5"), PadMap.read("SELECT=b5,b5", true).inputs(PadAction.SELECT));
	}
}
