package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import spdcoop.controller.logic.PadAction.Kind;

class PadMapTest {
	private static void sound(PadMap m, String what) {
		for (PadAction a : PadAction.values()) {
			assertTrue(m.inputs(a).size() <= m.kind(a).inputs, what + ": too many for " + a);
			assertTrue(a.allows(m.kind(a)), what + ": " + a + " cannot be done like that");
			assertTrue(m.kind(a) != Kind.HOLD || !m.has(a) || m.on(m.input(a, 0), Kind.PRESS).stream().noneMatch(PadAction::direct), what + ": " + a + " is on a direction");
			assertTrue(!a.essential() || !m.inputs(a).isEmpty(), what + ": nothing left for " + a);
			for (PadAction b : PadAction.values())
				if (a != b && !a.shares(b) && m.kind(a) == m.kind(b)) for (String i : m.inputs(a)) assertFalse(m.inputs(b).contains(i), what + ": " + i + " does " + a + " and " + b);
		}
	}

	@Test void theDefaultsWork() {
		sound(new PadMap(true), "gamepad");
		sound(new PadMap(false), "other");
	}

	@Test void aTakenButtonTradesPlaces() {
		PadMap m = new PadMap(true);
		PadMap.Change c = m.assign(PadAction.SELECT, Kind.PRESS, 0, "b1");
		assertTrue(c.done());
		assertEquals(PadAction.BACK, c.from());
		assertEquals(List.of("b1"), m.inputs(PadAction.SELECT));
		assertEquals(List.of("b0"), m.inputs(PadAction.BACK));
	}

	@Test void bagsAndEnemiesCanShareAButton() {
		PadMap m = new PadMap(true);
		assertTrue(m.assign(PadAction.BAG_LEFT, Kind.PRESS, 0, "b9").done());
		assertEquals(List.of("a4+"), m.inputs(PadAction.HEAL));
	}

	@Test void theQuickSlotButtonIsAlsoAttackAndTheQuickMenuHasNone() {
		for (boolean known : new boolean[] {true, false}) {
			assertEquals(List.of("b2"), new PadMap(known).inputs(PadAction.QUICKSWAP));
			assertEquals(List.of("b2"), new PadMap(known).inputs(PadAction.ATTACK));
			assertEquals(Kind.HOLD, new PadMap(known).kind(PadAction.QUICK));
			assertEquals(List.of("b3"), new PadMap(known).inputs(PadAction.QUICK));
		}
		PadMap g = new PadMap(true);
		assertTrue(g.assign(PadAction.SEARCH, Kind.PRESS, 0, "b2").done());
		assertEquals(List.of(), PadMap.read(g.write().replaceAll(";QUICKSWAP=[^;]*", ""), true).inputs(PadAction.QUICKSWAP));
	}

	/** As every version before this one wrote it. */
	private static String old(PadMap m) { return third(m).replace("version=3;", ""); }

	/** As the last version wrote it that could only press. */
	private static String third(PadMap m) {
		return m.write().replace("version=4", "version=3").replaceAll(";(QUICK|JOURNAL|CHAT)=[^;]*", ";$1=").replaceAll(";(AUTO|WAITING|RESTING|CHOOSE_\\w+|AIM_\\w+|ITEM_\\d+)=[^;]*", "")
				+ ";TARGET_LEFT=;TARGET_RIGHT=b18;ABILITY=";
	}

	@Test void anOlderMapGetsTheNewButtonsWhereItStillHadTheOldOnes() {
		String usual = old(new PadMap(true)).replace(";QUICK=;", ";QUICK=b17;").replace("QUICKSWAP=b2", "QUICKSWAP=b18");
		PadMap m = PadMap.read(usual, true);
		assertEquals(List.of("b3"), m.inputs(PadAction.QUICK));
		assertEquals(List.of("b2"), m.inputs(PadAction.QUICKSWAP));
		assertEquals(new PadMap(true).write(), m.write());
		assertEquals(List.of("b2"), PadMap.read(old(new PadMap(false)).replace("QUICKSWAP=b2", "QUICKSWAP="), false).inputs(PadAction.QUICKSWAP));
	}

	@Test void anOlderMapKeepsWhatThePlayerChose() {
		String chosen = old(new PadMap(true)).replace(";QUICK=;", ";QUICK=b5;").replace("QUICKSWAP=b2", "QUICKSWAP=b18").replace(";SEARCH=b7,b16", ";SEARCH=b2").replace("ATTACK=b2", "ATTACK=b17");
		PadMap m = PadMap.read(chosen, true);
		assertEquals(List.of("b5"), m.inputs(PadAction.QUICK));
		assertEquals(List.of("b17"), m.inputs(PadAction.ATTACK));
		assertEquals(List.of("b18"), m.inputs(PadAction.QUICKSWAP)); // X is taken
		sound(m, "an older map with its own buttons");
	}

	@Test void theQuickMenuCanHaveItsOldButtonBack() {
		PadMap m = new PadMap(true);
		assertTrue(m.assign(PadAction.QUICK, Kind.PRESS, 0, "b17").done());
		assertEquals(List.of("b17"), PadMap.read(m.write(), true).inputs(PadAction.QUICK));
	}

	/** Whoever changed their buttons before healing had one keeps every button where it was. */
	@Test void healingTakesNoButtonFromAnOlderMap() {
		String older = third(new PadMap(true)).replaceAll(";HEAL=[^;]*", "").replace(";ATTACK=b2", ";ATTACK=a4+");
		PadMap m = PadMap.read(older, true);
		assertEquals(List.of("a4+"), m.inputs(PadAction.ATTACK));
		assertEquals(List.of(), m.inputs(PadAction.HEAL));
		assertEquals(List.of(), m.inputs(PadAction.CHOOSE_HEAL));
		sound(m, "after reading an older map");
	}

	/** What was held before goes on being held, on the button that the player had for the rest of it. */
	@Test void whatWasAlwaysHeldIsOnTheListNow() {
		assertEquals(new PadMap(true).write(), PadMap.read(third(new PadMap(true)), true).write());
		PadMap m = PadMap.read(third(new PadMap(true)).replace("PAUSE=b6", "PAUSE=b4").replace("HERO=b4,b19", "HERO=b6").replace(";CHAT=", ";CHAT=b17").replace("EXTRA_1=", "EXTRA_1=b16").replace("SEARCH=b7,b16", "SEARCH=b7"), true);
		assertEquals("b4", m.input(PadAction.AUTO, Kind.HOLD, 0));
		assertEquals("b6", m.input(PadAction.JOURNAL, Kind.HOLD, 0));
		assertEquals("b17", m.input(PadAction.CHAT, Kind.PRESS, 0));
		assertEquals("", m.input(PadAction.CHAT, Kind.HOLD, 0));
		assertEquals("b16", m.input(PadAction.ITEM_1, Kind.HOLD, 0));
		assertEquals("b16", m.input(PadAction.AIM_1, Kind.DOUBLE, 0));
		sound(m, "an older map with buttons of its own");
	}

	@Test void anActionGoesByOneKindOnly() {
		PadMap m = new PadMap(true);
		assertEquals("b1", m.input(PadAction.CHAT, Kind.HOLD, 0));
		assertEquals("a5+", m.input(PadAction.AIM_RANGED, Kind.DOUBLE, 0));
		assertTrue(m.assign(PadAction.SEARCH, Kind.HOLD, 0, "b2").done());
		assertEquals(List.of("b2"), m.inputs(PadAction.SEARCH));
		assertEquals("", m.input(PadAction.SEARCH, Kind.PRESS, 0));
		assertEquals(List.of("b2"), m.inputs(PadAction.ATTACK)); // pressing it is still that
		assertTrue(m.assign(PadAction.SEARCH, Kind.DOUBLE, 0, "b3").done());
		assertEquals("", m.input(PadAction.SEARCH, Kind.HOLD, 0));
		assertTrue(m.assign(PadAction.SEARCH, Kind.PRESS, 1, "b7").done());
		assertEquals(List.of("b7"), m.inputs(PadAction.SEARCH));
		assertEquals(m.write(), PadMap.read(m.write(), true).write());
	}

	@Test void directionsSelectAndBackAreOnlyPressed() {
		PadMap m = new PadMap(true);
		for (PadAction a : new PadAction[] {PadAction.SELECT, PadAction.BACK, PadAction.MOVE_UP, PadAction.CURSOR_LEFT}) for (Kind k : new Kind[] {Kind.HOLD, Kind.DOUBLE}) assertFalse(m.assign(a, k, 0, "b17").done());
		assertEquals(new PadMap.Change(false, PadAction.MOVE_UP), m.assign(PadAction.SEARCH, Kind.HOLD, 0, "b11"));
		assertEquals(new PadMap(true).write(), m.write());
	}

	@Test void holdingAndDoubleTappingMoveAlong() {
		PadMap m = new PadMap(true);
		m.assign(PadAction.RANGED, Kind.PRESS, 0, "a4+"); // trades with Heal
		assertEquals(List.of("a5+"), m.inputs(PadAction.HEAL));
		assertEquals(List.of("a5+"), m.inputs(PadAction.CHOOSE_HEAL));
		assertEquals(List.of("a4+"), m.inputs(PadAction.CHOOSE_RANGED));
		assertEquals(List.of("a4+"), m.inputs(PadAction.AIM_RANGED));
		m.assign(PadAction.CHOOSE_RANGED, Kind.HOLD, 0, "b17"); // this one stays where it was put
		m.assign(PadAction.RANGED, Kind.PRESS, 0, "b15");
		assertEquals(List.of("b17"), m.inputs(PadAction.CHOOSE_RANGED));
		assertEquals(List.of("b15"), m.inputs(PadAction.AIM_RANGED));
	}

	@Test void theLastSelectCannotBeTakenAway() {
		PadMap m = new PadMap(true);
		assertFalse(m.assign(PadAction.ZOOM_IN, Kind.PRESS, 0, "b0").done());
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
				else {
					Kind k = Kind.values()[r.nextInt(3)];
					if (m.assign(a, k, r.nextInt(2), in).done()) assertTrue(m.inputs(a).contains(in) && m.kind(a) == k, a + " did not get " + in);
				}
				sound(m, "run " + run + " step " + i);
				assertEquals(m.write(), PadMap.read(m.write(), known).write());
			}
		}
	}

	@Test void aNewActionDoesNotTakeAButtonThePlayerHasUsed() {
		String old = third(new PadMap(true)).replaceAll(";(QUICK|HERO|SEARCH)=[^;]*", "").replace(";ZOOM_IN=", ";ZOOM_IN=b7");
		PadMap m = PadMap.read(old, true);
		sound(m, "an older map");
		assertEquals(List.of("b7"), m.inputs(PadAction.ZOOM_IN));
		assertEquals(List.of("b16"), m.inputs(PadAction.SEARCH));
		assertEquals(List.of("b4", "b19"), m.inputs(PadAction.HERO));
	}

	@Test void badTextFallsBackToTheDefaults() {
		String fresh = new PadMap(true).write();
		for (String s : new String[] {null, "", "junk", "WAIT=b7;EXAMINE=b4", "SELECT=", "SELECT=zz", "NOPE=b1;=;;", "SELECT=b999999"}) assertEquals(fresh, PadMap.read(s, true).write(), "" + s);
		assertEquals(List.of("b5"), PadMap.read("SELECT=b5,b5", true).inputs(PadAction.SELECT));
	}
}
