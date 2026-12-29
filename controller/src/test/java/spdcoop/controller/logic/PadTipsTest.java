package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import spdcoop.controller.logic.PadTips.Place;
import spdcoop.controller.logic.PadTips.Tip;

class PadTipsTest {
	private static final PadMap MAP = new PadMap(true);

	private static String label(List<Tip> tips, PadAction a) {
		return tips.stream().filter(t -> t.buttons().contains(a)).map(Tip::label).findFirst().orElse(null);
	}

	@Test
	void selectSaysWhatItWouldDo() {
		assertEquals("Interact", label(PadTips.list(Place.WALKING, false, false, null, null, PadTips.Pane.NONE, MAP), PadAction.SELECT));
		assertEquals("Approach", label(PadTips.list(Place.WALKING, true, false, null, null, PadTips.Pane.NONE, MAP), PadAction.SELECT));
		assertEquals("Attack", label(PadTips.list(Place.WALKING, true, true, null, null, PadTips.Pane.NONE, MAP), PadAction.SELECT));
		assertEquals("Throw", label(PadTips.list(Place.AIMING, true, true, null, null, PadTips.Pane.NONE, MAP), PadAction.RANGED));
	}

	@Test
	void theModeIsOnlyThereInRealTime() {
		assertEquals(null, label(PadTips.list(Place.WALKING, false, false, null, null, PadTips.Pane.NONE, MAP), PadAction.MODE));
		assertEquals("Menu, hold: Set manual", label(PadTips.list(Place.WALKING, false, false, true, null, PadTips.Pane.NONE, MAP), PadAction.PAUSE));
		assertEquals("Menu, hold: Set auto", label(PadTips.list(Place.WALKING, false, false, false, null, PadTips.Pane.NONE, MAP), PadAction.PAUSE));
		assertEquals("Menu", label(PadTips.list(Place.WALKING, false, false, null, null, PadTips.Pane.NONE, MAP), PadAction.PAUSE));
	}

	@Test
	void anAbilityThatIsReadyIsNamedFirst() {
		assertEquals("Ability", label(PadTips.list(Place.WALKING, false, false, true, "Ability", PadTips.Pane.NONE, MAP), PadAction.MODE));
		assertEquals("Ability", label(PadTips.list(Place.WALKING, false, false, null, "Ability", PadTips.Pane.NONE, MAP), PadAction.MODE));
	}

	/** One button must not promise two things at once, whatever the controller. */
	@Test
	void noButtonIsShownTwice() {
		for (Place p : Place.values()) for (boolean known : new boolean[] {true, false}) {
			var seen = new HashSet<String>();
			List<Tip> tips = PadTips.list(p, true, true, true, "Ability", PadTips.Pane.NONE, MAP);
			assertFalse(tips.isEmpty());
			for (Tip t : tips) for (PadAction a : t.buttons()) {
				List<String> in = a.defaults(known);
				if (!in.isEmpty()) assertTrue(seen.add(in.get(0)), p + " shows " + in.get(0) + " twice");
			}
		}
	}

	@Test
	void theInventorySaysWhatXWouldDoAndWhenWaitingDoesNothing() {
		assertEquals("Quick slot on/off", label(pane(false, true, false, true), PadAction.QUICKSWAP));
		assertEquals("Quick slot on/off", label(pane(false, true, true, true), PadAction.QUICKSWAP));
		assertEquals("Take out", label(pane(true, true, true, true), PadAction.QUICKSWAP));
		assertEquals("Choose item", label(pane(true, false, false, true), PadAction.QUICKSWAP));
		assertEquals(null, label(pane(true, true, true, true), PadAction.SLOT_LEFT));
		for (boolean can : new boolean[] {true, false})
			assertEquals(!can, pane(false, true, false, can).stream().filter(t -> t.label().equals("Wait")).findFirst().orElseThrow().off());
	}

	@Test
	void theQuickslotButtonIsFadedForWhatCannotGoInOne() {
		for (Place p : new Place[] {Place.PANE, Place.BAG}) for (boolean fits : new boolean[] {true, false}) {
			List<Tip> tips = PadTips.list(p, false, false, true, null, new PadTips.Pane(false, true, false, fits, true), MAP);
			assertEquals(!fits, tips.stream().filter(t -> t.buttons().contains(PadAction.QUICKSWAP)).findFirst().orElseThrow().off());
		}
	}

	private static List<Tip> pane(boolean row, boolean item, boolean quick, boolean canWait) {
		return PadTips.list(Place.PANE, false, false, true, null, new PadTips.Pane(row, item, quick, item, canWait), MAP);
	}

	@Test
	void theLastOnesGoWhenThereIsNoRoom() {
		assertEquals(3, PadTips.fitting(List.of(10f, 10f, 10f), 5, 40));
		assertEquals(2, PadTips.fitting(List.of(10f, 10f, 10f), 5, 39));
		assertEquals(0, PadTips.fitting(List.of(10f), 5, 9));
		assertEquals(0, PadTips.fitting(List.of(), 5, 9));
	}
}
