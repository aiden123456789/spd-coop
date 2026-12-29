package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import spdcoop.controller.logic.PadNames.Family;
import spdcoop.controller.logic.PadTips.Place;
import spdcoop.controller.logic.PadWords.Line;
import spdcoop.controller.logic.PadWords.Page;
import spdcoop.controller.logic.PadWords.Rules;

class PadSheetTest {
	private static final Rules RULES = new Rules(false, false, false);
	private static final float[] STILL = new float[4];

	private static List<String> words(Page page, String key, PadMap map, boolean known, Rules rules) {
		return PadWords.label(page, key, map, known, rules).stream().map(Line::text).toList();
	}

	@Test
	void everyButtonIsOnThePicture() {
		for (Family f : Family.values()) {
			Map<String, PadArt.Spot> spots = new PadArt(f).spots();
			for (String k : List.of("a4+", "a5+", "b0", "b1", "b2", "b3", "b6", "b10", PadArt.LEFT, PadArt.RIGHT, PadArt.PAD)) assertTrue(spots.containsKey(k), f + " " + k);
			assertEquals(f != Family.GAMECUBE, spots.containsKey("b9"), "a left bumper on " + f);
			assertEquals(f == Family.STEAM, spots.containsKey("b16"), "buttons on the back of " + f);
			spots.forEach((k, s) -> assertTrue(s.x() > 0 && s.x() < PadArt.WIDTH && s.y() > 0 && s.y() < PadArt.HEIGHT, f + " " + k));
		}
	}

	private static void all(Consumer<PadSheet> check) {
		for (Family f : Family.values()) for (Page p : Page.values()) for (boolean known : new boolean[] {true, false}) {
			Map<String, List<Line>> labels = PadSheet.labels(f, p, new PadMap(known), known, RULES);
			check.accept(PadSheet.wide(f, labels, Set.of(), STILL));
			for (int width : new int[] {120, 156, 200}) check.accept(PadSheet.narrow(f, labels, Set.of(), STILL, width, width >= PadSheet.NARROW));
		}
	}

	@Test
	void noTwoWordsAreInOnePlace() {
		all(s -> {
			for (PadSheet.Text a : s.texts) {
				assertTrue(a.y() >= 0 && a.y() + 8 <= s.height, a + " in " + s.height);
				for (PadSheet.Text b : s.texts) if (a != b && a.x() / 100 == b.x() / 100 && a.before() == b.before() && (s.width > 156 || Math.abs(a.x() - b.x()) < 40))
					assertTrue(Math.abs(a.y() - b.y()) >= 9, a + " and " + b);
			}
		});
	}

	@Test
	void buttonsSayWhatHoldingDoes() {
		PadMap m = new PadMap(true);
		assertEquals(List.of("Cursor", "press: Ability", "hold: Choose", "double tap: Auto-aim"), words(Page.DUNGEON, PadArt.RIGHT, m, true, RULES));
		assertEquals(List.of("Pause", "hold: Auto / Manual"), words(Page.DUNGEON, "b6", m, true, RULES));
		assertEquals(List.of("Hero and talents", "hold: Journal"), words(Page.DUNGEON, "b4", m, true, RULES));
		assertEquals(List.of("Back"), words(Page.DUNGEON, "b1", m, true, RULES));
		assertEquals(List.of("Back", "hold: Chat"), words(Page.DUNGEON, "b1", m, true, new Rules(false, false, true)));
	}

	@Test
	void aChangedButtonShowsWhatItDoesNow() {
		PadMap m = new PadMap(true);
		assertFalse(PadWords.label(Page.DUNGEON, "b2", m, true, RULES).get(0).changed());
		m.assign(PadAction.HERO, PadAction.Kind.PRESS, 0, "b2");
		Line now = PadWords.label(Page.DUNGEON, "b2", m, true, RULES).get(0);
		assertEquals("Hero and talents", now.text());
		assertTrue(now.changed());
		m.clear(PadAction.HERO, 0);
		assertEquals(List.of(), words(Page.DUNGEON, "b2", m, true, RULES));
		m.assign(PadAction.EXTRA_1, PadAction.Kind.PRESS, 0, "b2");
		assertEquals(List.of("Extra ability (1)", "hold: Choose", "double tap: Auto-aim"), words(Page.DUNGEON, "b2", m, true, RULES));
	}

	@Test
	void oneDirectionCanDoSomethingElse() {
		PadMap m = new PadMap(true);
		m.assign(PadAction.HERO, PadAction.Kind.PRESS, 0, "b11");
		assertEquals(List.of("Walk", "up: Hero and talents", "up: hold: Journal"), words(Page.DUNGEON, PadArt.PAD, m, true, RULES));
	}

	@Test
	void whatDoesNotMoveThroughTheInventoryWalks() {
		PadMap m = new PadMap(true);
		for (boolean stick : new boolean[] {true, false}) {
			Rules only = new Rules(!stick, stick, false);
			assertEquals(stick ? "Walk" : "Move", words(Page.INVENTORY, PadArt.PAD, m, true, only).get(0));
			assertEquals(stick ? "Move" : "Walk", words(Page.INVENTORY, PadArt.LEFT, m, true, only).get(0));
		}
	}

	@Test
	void anUnknownControllerIsGuessedAt() {
		PadMap m = new PadMap(false);
		assertEquals(List.of("Previous quickslot"), words(Page.DUNGEON, "b9", m, false, RULES));
		assertEquals(List.of("Walk"), words(Page.DUNGEON, PadArt.PAD, m, false, RULES));
	}

	/** The row of tips at the bottom of the screen and the picture must not disagree about which buttons do something. */
	@Test
	void whateverATipNamesIsOnItsPage() {
		Map<Place, Page> pages = Map.of(Place.WALKING, Page.DUNGEON, Place.AIMING, Page.AIMING, Place.PANE, Page.INVENTORY, Place.WHEEL, Page.WHEELS, Place.HEALING, Page.WHEELS,
				Place.RANGED, Page.WHEELS);
		pages.forEach((place, page) -> {
			for (PadTips.Tip t : PadTips.list(place, true, true, true, "Ability", PadTips.Pane.NONE, new PadMap(true)))
				for (PadAction a : t.buttons()) assertFalse(PadWords.of(page, a, RULES).isEmpty(), place + ": " + t.label());
		});
	}
}
