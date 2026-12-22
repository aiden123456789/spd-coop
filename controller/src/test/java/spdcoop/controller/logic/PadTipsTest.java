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
	private static String label(List<Tip> tips, PadAction a) {
		return tips.stream().filter(t -> t.buttons().contains(a)).map(Tip::label).findFirst().orElse(null);
	}

	@Test
	void selectSaysWhatItWouldDo() {
		assertEquals("Interact", label(PadTips.list(Place.WALKING, false, false, null), PadAction.SELECT));
		assertEquals("Approach", label(PadTips.list(Place.WALKING, true, false, null), PadAction.SELECT));
		assertEquals("Attack", label(PadTips.list(Place.WALKING, true, true, null), PadAction.SELECT));
		assertEquals("Fire", label(PadTips.list(Place.AIMING, true, true, null), PadAction.SELECT));
	}

	@Test
	void theModeIsOnlyThereInRealTime() {
		assertEquals(null, label(PadTips.list(Place.WALKING, false, false, null), PadAction.MODE));
		assertEquals("Set manual", label(PadTips.list(Place.WALKING, false, false, true), PadAction.MODE));
		assertEquals("Set auto", label(PadTips.list(Place.WALKING, false, false, false), PadAction.MODE));
	}

	/** One button must not promise two things at once, whatever the controller. */
	@Test
	void noButtonIsShownTwice() {
		for (Place p : Place.values()) for (boolean known : new boolean[] {true, false}) {
			var seen = new HashSet<String>();
			List<Tip> tips = PadTips.list(p, true, true, true);
			assertFalse(tips.isEmpty());
			for (Tip t : tips) for (PadAction a : t.buttons()) {
				List<String> in = a.defaults(known);
				if (!in.isEmpty()) assertTrue(seen.add(in.get(0)), p + " shows " + in.get(0) + " twice");
			}
		}
	}

	@Test
	void theLastOnesGoWhenThereIsNoRoom() {
		assertEquals(3, PadTips.fitting(List.of(10f, 10f, 10f), 5, 40));
		assertEquals(2, PadTips.fitting(List.of(10f, 10f, 10f), 5, 39));
		assertEquals(0, PadTips.fitting(List.of(10f), 5, 9));
		assertEquals(0, PadTips.fitting(List.of(), 5, 9));
	}
}
