package spdcoop.soundtrack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import spdcoop.soundtrack.BossWatch.Boss;
import spdcoop.soundtrack.Score.Where;

class ScoreTest {
	private static final float DT = 1 / 60f;

	/** Notes what plays, and how loud. */
	private static final class Tape implements Deck {
		final Map<Clip, Float> playing = new EnumMap<>(Clip.class);
		final List<Clip> started = new ArrayList<>();
		int corrupted, clean;
		@Override public void start(Clip c, int take, boolean loop, float level) {
			assertTrue(take >= 0 && take <= c.corrupted);
			assertTrue(take > 0 || !c.neverClean(), c + " played clean");
			assertTrue(Clip.class.getResource("/spdcoop/soundtrack/" + c.file(take)) != null, c.file(take));
			if (c.corrupted > 0 && !c.neverClean()) {
				if (take > 0) corrupted++;
				else clean++;
			}
			assertFalse(playing.containsKey(c), c + " started twice");
			playing.put(c, level);
			started.add(c);
		}
		@Override public void level(Clip c, float level) { assertTrue(playing.replace(c, level) != null); }
		@Override public void hold(Clip c, boolean held) { throw new AssertionError(); }
		@Override public void drip(float from) { throw new AssertionError(); }
		@Override public void stop(Clip c) { assertTrue(playing.remove(c) != null); }
	}

	private final Tape tape = new Tape();
	private final Score score = new Score(tape, new Random(7));

	private void run(float seconds, Where where, int depth, Boss boss) {
		for (float t = 0; t < seconds; t += DT) score.tick(DT, where, depth, boss);
	}

	private Set<Clip> now() { return tape.playing.keySet(); }

	@Test void theMenuHasItsAmbienceAlone() {
		run(200, Where.MENU, 0, Boss.NONE);
		assertEquals(Set.of(Clip.MENU), now());
		assertEquals(1f, tape.playing.get(Clip.MENU), 0.001f);
	}

	@Test void theDungeonAlternatesAndPlaysEveryOverlayBeforeRepeating() {
		run(5, Where.MENU, 0, Boss.NONE);
		tape.started.clear();
		boolean wasAlone = true;
		int alone = 0;
		for (float t = 0; t < 6000; t += DT) {
			score.tick(DT, Where.DUNGEON, 2, Boss.NONE);
			assertTrue(now().contains(Clip.SILENT));
			assertTrue(t < 2 || now().size() <= 2, "one overlay at a time, but " + now());
			boolean isAlone = now().size() == 1;
			if (isAlone && !wasAlone) alone++;
			wasAlone = isAlone;
		}
		List<Clip> overlays = tape.started.stream().filter(c -> c != Clip.SILENT).toList();
		int n = Clip.OVERLAYS.size();
		assertTrue(overlays.size() >= 2 * n, "two rounds of all " + n);
		assertTrue(alone >= overlays.size() - 1, "alone between any two");
		for (int i = 0; i + n <= overlays.size(); i += n)
			assertEquals(EnumSet.copyOf(Clip.OVERLAYS), EnumSet.copyOf(overlays.subList(i, i + n)));
		assertEquals(0.5f, tape.corrupted / (float) (tape.corrupted + tape.clean), 0.13f, "half of them corrupted");
		for (int i = 1; i < overlays.size(); i++) assertFalse(overlays.get(i) == overlays.get(i - 1));
	}

	@Test void thePianoPlaysOnTheWayDownOnly() {
		run(2, Where.DUNGEON, 3, Boss.NONE); // a save opened on floor 3
		assertFalse(tape.started.contains(Clip.BROKEN_PIANO));
		run(1, Where.BETWEEN, 4, Boss.NONE);
		assertEquals(Set.of(Clip.SILENT), now());
		run(1, Where.DUNGEON, 4, Boss.NONE);
		assertEquals(Set.of(Clip.SILENT, Clip.BROKEN_PIANO), now());
		run(1, Where.DUNGEON, 5, Boss.NONE); // down again while it plays
		assertEquals(2, tape.started.stream().filter(c -> c == Clip.BROKEN_PIANO).count());
		run(14, Where.DUNGEON, 5, Boss.NONE);
		int before = tape.started.size();
		run(3, Where.DUNGEON, 4, Boss.NONE);
		assertFalse(tape.started.subList(before, tape.started.size()).contains(Clip.BROKEN_PIANO));
	}

	@Test void enteringTheDungeonIsAWayDownToo() {
		run(3, Where.MENU, 0, Boss.NONE);
		run(3, Where.DUNGEON, 1, Boss.NONE);
		assertEquals(Set.of(Clip.SILENT, Clip.BROKEN_PIANO), now());
		run(20, Where.DUNGEON, 6, Boss.NONE);
		score.arrived(); // died and began again, without the menu
		run(1, Where.DUNGEON, 1, Boss.NONE);
		assertTrue(now().contains(Clip.BROKEN_PIANO));
		int before = tape.started.size();
		score.arrived(); // the game's sound and the deeper floor together are still one piano
		run(1, Where.DUNGEON, 2, Boss.NONE);
		assertEquals(before + 1, tape.started.size());
		score.clear(); // switched off and on in the settings
		run(3, Where.DUNGEON, 1, Boss.NONE);
		assertEquals(Set.of(Clip.SILENT), now());
	}

	@Test void aFallHasNoPiano() {
		run(5, Where.DUNGEON, 1, Boss.NONE);
		run(20, Where.DUNGEON, 2, Boss.NONE);
		int before = tape.started.size();
		score.fell();
		run(1, Where.DUNGEON, 3, Boss.NONE);
		assertFalse(tape.started.subList(before, tape.started.size()).contains(Clip.BROKEN_PIANO));
		run(20, Where.DUNGEON, 3, Boss.NONE);
		run(0.1f, Where.DUNGEON, 4, Boss.NONE);
		assertTrue(now().contains(Clip.BROKEN_PIANO));
		score.fell(); // in a network game the floor is there first
		run(1, Where.DUNGEON, 4, Boss.NONE);
		assertFalse(now().contains(Clip.BROKEN_PIANO));
	}

	@Test void aBossFightFromTheStairsToTheEnd() {
		run(5, Where.DUNGEON, 4, Boss.NONE);
		score.arrived();
		run(40, Where.DUNGEON, 5, Boss.WAITING);
		assertFalse(tape.started.contains(Clip.BROKEN_PIANO), "no piano where a boss waits");
		assertEquals(Set.of(Clip.SILENT, Clip.BUILD_UP), now());
		run(1.5f, Where.DUNGEON, 5, Boss.SEEN);
		assertEquals(0.5f, tape.playing.get(Clip.BUILD_UP), 0.03f);
		assertFalse(now().contains(Clip.BOSS_2));
		run(1.6f, Where.DUNGEON, 5, Boss.SEEN);
		assertEquals(Set.of(Clip.SILENT, Clip.BOSS_2), now());
		run(300, Where.DUNGEON, 5, Boss.SEEN);
		assertEquals(Set.of(Clip.SILENT, Clip.BOSS_2), now());
		run(1.5f, Where.DUNGEON, 5, Boss.NONE);
		assertEquals(0.5f, tape.playing.get(Clip.BOSS_2), 0.03f);
		run(2, Where.DUNGEON, 5, Boss.NONE);
		assertEquals(Set.of(Clip.SILENT), now());
		run(21, Where.DUNGEON, 5, Boss.NONE);
		assertEquals(2, now().size());
	}

	@Test void everyBossHasTheirOwnMusic() {
		List<Clip> theirs = List.of(Clip.BOSS_2, Clip.BOSS_4, Clip.BOSS, Clip.BOSS_5, Clip.BOSS_3);
		for (int i = 0; i < 5; i++) {
			int depth = 5 * (i + 1);
			run(5, Where.DUNGEON, depth, Boss.WAITING);
			run(250, Where.DUNGEON, depth, Boss.SEEN);
			assertEquals(Set.of(Clip.SILENT, theirs.get(i)), now());
			run(5, Where.DUNGEON, depth, Boss.NONE);
			assertFalse(now().contains(theirs.get(i)));
		}
	}

	@Test void aFightWithAShopkeeperHasItsBeat() {
		run(30, Where.DUNGEON, 6, Boss.NONE);
		for (float t = 0; t < 2; t += DT) score.tick(DT, Where.DUNGEON, 6, Boss.NONE, true);
		assertEquals(Set.of(Clip.SILENT, Clip.SHOPKEEPER), now());
		run(4, Where.DUNGEON, 6, Boss.NONE);
		assertFalse(now().contains(Clip.SHOPKEEPER));
		for (float t = 0; t < 2; t += DT) score.tick(DT, Where.DUNGEON, 5, Boss.SEEN, true);
		assertTrue(now().contains(Clip.BOSS_2) && !now().contains(Clip.SHOPKEEPER), "a boss goes first");
		run(4, Where.DUNGEON, 6, Boss.NONE);
		assertFalse(now().contains(Clip.BOSS_2));
	}

	@Test void aShopkeeperIsHeardWhileHeIsNear() {
		KeeperWatch w = new KeeperWatch();
		Object floor = new Object();
		assertFalse(w.look(1, floor, true, false), "angry, but not seen yet");
		assertTrue(w.look(1, floor, true, true));
		assertTrue(w.look(5, floor, true, false), "round the corner");
		assertFalse(w.look(8, floor, true, false), "lost him");
		assertTrue(w.look(1, floor, true, true));
		assertFalse(w.look(1, floor, false, false), "dead");
		assertTrue(w.look(1, floor, true, true));
		assertFalse(w.look(1, new Object(), true, false), "another floor");
	}

	@Test void aBossKilledDuringTheFadeGetsNoMusic() {
		run(5, Where.DUNGEON, 5, Boss.WAITING);
		run(1, Where.DUNGEON, 5, Boss.SEEN);
		run(5, Where.DUNGEON, 5, Boss.NONE);
		assertFalse(tape.started.contains(Clip.BOSS_2));
		assertEquals(Set.of(Clip.SILENT), now());
	}

	@Test void backToTheMenuFromAnywhere() {
		run(5, Where.DUNGEON, 5, Boss.WAITING);
		run(10, Where.DUNGEON, 5, Boss.SEEN);
		run(2, Where.MENU, 5, Boss.NONE);
		assertEquals(Set.of(Clip.MENU), now());
		run(2, Where.DUNGEON, 9, Boss.NONE); // another save, deeper: no stairs were taken
		assertEquals(Set.of(Clip.SILENT), now());
		score.clear();
		assertTrue(now().isEmpty());
	}

	@Test void bossesComeAndGo() {
		BossWatch w = new BossWatch();
		Object floor = new Object();
		assertEquals(Boss.WAITING, w.look(floor, true, false, false, false, false), "not there yet");
		assertEquals(Boss.WAITING, w.look(floor, true, false, true, true, false), "there, out of sight");
		assertEquals(Boss.SEEN, w.look(floor, true, false, true, true, true));
		assertEquals(Boss.SEEN, w.look(floor, true, false, true, false, false), "Tengu between his two rooms");
		assertEquals(Boss.NONE, w.look(floor, true, false, false, false, false), "dead, and the doors open");
		assertEquals(Boss.NONE, w.look(floor, true, false, false, false, false));
		assertEquals(Boss.NONE, w.look(new Object(), true, true, false, false, false), "back on a beaten boss's floor");
		assertEquals(Boss.NONE, w.look(new Object(), false, false, false, false, false), "a floor without one");
	}

	@Test void theLastBossIsFollowedByASongAndTheFloorBelowHasAnother() {
		run(1, Where.DUNGEON, 24, Boss.NONE);
		run(20, Where.DUNGEON, 25, Boss.WAITING);
		run(60, Where.DUNGEON, 25, Boss.SEEN);
		assertFalse(tape.started.contains(Clip.AFTER_FINAL_BOSS));
		run(2.5f, Where.DUNGEON, 25, Boss.NONE);
		assertFalse(tape.started.contains(Clip.AFTER_FINAL_BOSS)); // the fight's music goes first
		run(5, Where.DUNGEON, 25, Boss.NONE);
		assertEquals(Set.of(Clip.SILENT, Clip.AFTER_FINAL_BOSS), now());
		tape.started.clear();
		run(300, Where.DUNGEON, 25, Boss.NONE);
		assertEquals(List.of(), tape.started); // nothing on top of it
		run(3, Where.BETWEEN, 26, Boss.NONE);
		score.arrived();
		run(5, Where.DUNGEON, 26, Boss.NONE);
		assertEquals(List.of(Clip.LAST_FLOOR), tape.started);
		assertEquals(Set.of(Clip.SILENT, Clip.LAST_FLOOR), now());
		assertEquals(1f, tape.playing.get(Clip.LAST_FLOOR), 0.001f);
		// Back up with the Amulet, and quickly down and up again.
		run(1, Where.DUNGEON, 25, Boss.NONE);
		run(1, Where.DUNGEON, 26, Boss.NONE);
		run(5, Where.DUNGEON, 25, Boss.NONE);
		assertEquals(Set.of(Clip.SILENT, Clip.AFTER_FINAL_BOSS), now());
		run(4, Where.DUNGEON, 24, Boss.NONE);
		assertEquals(Set.of(Clip.SILENT), now());
		run(30, Where.DUNGEON, 24, Boss.NONE);
		assertTrue(tape.started.stream().anyMatch(Clip.OVERLAYS::contains));
	}

	@Test void aSongEndsWithTheGame() {
		run(5, Where.DUNGEON, 26, Boss.NONE);
		run(3, Where.MENU, 0, Boss.NONE);
		assertEquals(Set.of(Clip.MENU), now());
		run(40, Where.DUNGEON, 1, Boss.NONE);
		assertFalse(now().contains(Clip.LAST_FLOOR));
	}
}
