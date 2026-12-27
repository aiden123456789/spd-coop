package spdcoop.splitscreen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.InputProcessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import spdcoop.api.LocalPads;
import spdcoop.splitscreen.Panes.Pane;

class SplitTest {
	private static LocalPads.Pad pad(int id, String family, String... down) {
		return new LocalPads.Pad(id, family + " pad", "gamepad", family, true, Map.of(), Set.of(down));
	}

	@Test void panesCoverTheScreen() {
		Pane screen = new Pane(-1921, 7, 1921, 1079);
		for (int n = 1; n <= Seats.MOST; n++) {
			for (boolean stacked : new boolean[] {false, true}) {
				List<Pane> all = Panes.share(screen, n, stacked);
				assertEquals(n, all.size());
				if (n != 3) assertEquals(1921L * 1079, all.stream().mapToLong(p -> (long) p.width() * p.height()).sum());
			}
		}
		assertEquals(new Pane(0, 0, 960, 1080), Panes.share(new Pane(0, 0, 1920, 1080), 2, false).get(0));
		assertEquals(new Pane(0, 540, 1920, 540), Panes.share(new Pane(0, 0, 1920, 1080), 2, true).get(1));
		for (boolean stacked : new boolean[] {false, true}) assertEquals(new Pane(0, 540, 960, 540), Panes.share(new Pane(0, 0, 1920, 1080), 3, stacked).get(2));
		assertEquals(screen, Pane.read(screen.write()));
	}

	@Test void aSmallWindowGetsRoomForTwo() {
		Pane screen = new Pane(1920, 0, 1920, 1080), large = new Pane(1920, 0, 1920, 1000);
		assertEquals(large, Panes.roomy(large, screen));
		assertEquals(new Pane(2265, 90, 1230, 820), Panes.roomy(new Pane(2480, 200, 800, 600), screen));
		for (Pane at : new Pane[] {new Pane(1900, -40, 800, 600), new Pane(3500, 700, 720, 400)}) {
			Pane p = Panes.roomy(at, screen);
			assertTrue(p.x() >= 1920 && p.x() + p.width() <= 3840 && p.y() > 0 && p.y() + p.height() < 1080, p.toString());
		}
		Pane low = Panes.roomy(new Pane(100, 50, 800, 600), new Pane(0, 0, 1366, 768));
		assertTrue(low.height() == 652 && low.y() + low.height() < 768 && low.x() + low.width() <= 1366, low.toString());
	}

	@Test void aControllerSurvivesTheWay() {
		LocalPads.Pad p = new LocalPads.Pad(3, "Odd\tname", "057e_2009_n", "NINTENDO", false, Map.of("a0-", 0.25f, "h0u", 1f), Set.of());
		LocalPads.Pad q = PadLine.read(PadLine.write(p));
		assertEquals("Odd name", q.name());
		assertEquals(p.inputs(), q.inputs());
		assertEquals(p.profile(), q.profile());
		assertEquals(false, q.known());
		assertEquals(Map.of(), PadLine.read(PadLine.write(pad(1, "XBOX"))).inputs());
		assertNull(PadLine.read(PadLine.write(null)));
	}

	@Test void whoIsAddedWithTheMouseGetsTheNextController() {
		Seats s = new Seats();
		Seats.Seat one = new Seats.Seat("A", "MAGE"), two = new Seats.Seat("B", "MAGE");
		s.all.add(one);
		assertNull(s.bare()); // has the mouse
		s.all.add(two);
		assertEquals(two, s.bare());
		Seats.give(two, pad(1, "XBOX"));
		assertNull(s.bare());
		s.toKeyboard(two); // and the other one gets the controller for it
		assertNull(s.bare());
		assertEquals(two, s.keyboard());
	}

	@Test void whatIsHeldAtFirstDoesNotCount() {
		Seats s = new Seats();
		assertTrue(s.pressed(List.of(pad(1, "XBOX", "b0"))).isEmpty());
		assertTrue(s.pressed(List.of(pad(1, "XBOX", "b0"))).isEmpty());
		assertTrue(s.pressed(List.of(pad(1, "XBOX"))).isEmpty());
		assertEquals(Set.of("b0"), s.pressed(List.of(pad(1, "XBOX", "b0"))).values().iterator().next());
	}

	@Test void aPretendCopyDoesNotJoin() {
		Seats s = new Seats();
		List<LocalPads.Pad> pads = List.of(pad(1, "XBOX_360"), pad(2, "PLAYSTATION"));
		s.ask(pads.get(0));
		assertTrue(s.joining(pads, 0.05f).isEmpty());
		s.ask(pads.get(1));
		assertEquals(List.of(pads.get(1)), s.joining(pads, 0.1f));
		s.all.add(new Seats.Seat("Ann", "MAGE"));
		Seats.give(s.all.get(0), pads.get(1));
		pads.forEach(s::ask);
		assertTrue(s.joining(pads, 1).isEmpty());
		// By itself it is somebody else's.
		s.ask(pads.get(0));
		assertEquals(List.of(pads.get(0)), s.joining(pads, 1));
	}

	@Test void twoOfAKindJoinTogether() {
		Seats s = new Seats();
		List<LocalPads.Pad> pads = List.of(pad(1, "XBOX"), pad(2, "XBOX"));
		pads.forEach(s::ask);
		assertEquals(pads, s.joining(pads, 1));
	}

	@Test void pluggedInAgain() {
		Seats s = new Seats();
		s.all.add(new Seats.Seat("Ann", "MAGE"));
		Seats.give(s.all.get(0), pad(1, "XBOX"));
		assertEquals(false, s.replug(List.of(pad(1, "XBOX"), pad(5, "XBOX"))));
		assertEquals(true, s.replug(List.of(pad(5, "XBOX"))));
		assertEquals(5, s.all.get(0).pad);
	}

	@Test void namesDiffer() {
		Seats s = new Seats();
		s.all.add(new Seats.Seat("Ann", "MAGE"));
		assertEquals("ann 2", s.free("ann", null));
		assertEquals("Ann", s.free("Ann", s.all.get(0)));
	}

	@Test void anyPlayerCanHaveTheKeyboard() {
		Seats s = new Seats();
		assertNull(s.keyboard());
		Seats.Seat one = new Seats.Seat("Ann", "MAGE"), two = new Seats.Seat("Bob", "ROGUE");
		s.all.addAll(List.of(one, two));
		Seats.give(two, pad(5, "XBOX"));
		assertEquals(one, s.keyboard());
		s.toKeyboard(two);
		assertEquals(two, s.keyboard());
		assertEquals(5, one.pad, "the controller goes to who had the keyboard");
		Seats.give(two, pad(6, "XBOX"));
		assertEquals(one, s.keyboard(), "with a controller for everybody it is the first player's");
		s.toKeyboard(two);
		assertTrue(one.pad == 5 && two.pad == LocalPads.NONE);
	}

	/** Writes down what it is told. */
	private static InputProcessor game(List<String> heard, String who) {
		return (InputProcessor) java.lang.reflect.Proxy.newProxyInstance(SplitTest.class.getClassLoader(), new Class<?>[] {InputProcessor.class}, (proxy, m, a) -> {
			heard.add(who + " " + m.getName() + " " + a[0]);
			return true;
		});
	}

	@Test void theKeyboardGoesToWhoPlaysWithIt() {
		List<String> heard = new ArrayList<>();
		InputProcessor there = game(heard, "two");
		Keyboard k = new Keyboard(game(heard, "one"));
		k.keyDown(51);
		k.give(line -> Keyboard.press(line, there));
		k.keyUp(51); // is up already
		k.keyDown(29);
		k.keyTyped('\u00e9');
		k.mouseMoved(3, 4);
		k.give(null);
		k.keyDown(32);
		k.keyUp(32);
		assertEquals(List.of("one keyDown 51", "one keyUp 51", "two keyDown 29", "two keyTyped \u00e9", "one mouseMoved 3", "two keyUp 29", "one keyDown 32", "one keyUp 32"), heard);
	}
}
