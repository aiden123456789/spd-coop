package spdcoop.soundtrack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntPredicate;
import org.junit.jupiter.api.Test;

class StepsTest {
	private static final float DT = 1 / 60f;

	private static final class Tape implements Deck {
		final Set<Clip> heard = new TreeSet<>();
		final List<Clip> started = new ArrayList<>();
		final List<Float> drips = new ArrayList<>();
		@Override public void start(Clip c, int take, boolean loop, float level) { assertTrue(heard.add(c)); started.add(c); }
		@Override public void level(Clip c, float level) { assertTrue(heard.contains(c) && level >= 0 && level <= 1); }
		@Override public void hold(Clip c, boolean held) { assertTrue(held ? heard.remove(c) : heard.add(c)); }
		@Override public void stop(Clip c) { heard.remove(c); }
		@Override public void drip(float from) { drips.add(from); }
	}

	private final Tape tape = new Tape();
	private final Steps steps = new Steps(tape);
	private final Waders waders = new Waders();
	private final Object floor = new Object();

	private void run(float seconds, boolean wading) { for (float t = 0; t < seconds; t += DT) steps.tick(DT, wading, false); }

	private boolean wade(float seconds, int pos, boolean inWater, boolean mine) {
		boolean heard = false;
		for (float t = 0; t < seconds; t += DT) heard = waders.tick(DT, floor, List.of(new Waders.Walker("someone", pos, inWater, mine)));
		return heard;
	}

	@Test void theCupsTakeTurns() {
		run(30, true);
		assertEquals(List.of(Clip.CUP_OF_ICE, Clip.CUP_OF_ICE_2, Clip.CUP_OF_ICE), tape.started.subList(0, 3));
		int before = tape.started.size();
		run(0.5f, false);
		assertEquals(Set.of(), tape.heard);
		Clip last = tape.started.get(before - 1);
		run(0.1f, true);
		assertTrue(tape.started.get(before) != last, "the next puddle has the other one");
	}

	@Test void onesOwnHeroIsHeardUntilOutOfTheWaterAndOthersWhileTheyWalk() {
		assertFalse(wade(3, 10, true, true), "arrived in it, but has not waded yet");
		assertTrue(wade(30, 11, true, true));
		assertFalse(wade(DT, 12, false, true));
		waders.tick(DT, null, List.of());
		wade(DT, 20, true, false);
		assertTrue(wade(0.5f, 21, true, false));
		assertTrue(wade(0.5f, 22, true, false));
		assertFalse(wade(1, 22, true, false), "stands in it");
		assertTrue(wade(DT, 23, true, false));
		assertFalse(waders.tick(DT, floor, List.of()), "out of sight");
	}

	@Test void grassStopsWhenATurnGoesByWithoutIt() {
		for (int i = 0; i < 5; i++) {
			steps.tick(DT, false, true);
			run(0.7f, false);
			assertEquals(Set.of(Clip.GRASS), tape.heard);
		}
		run(0.6f, false);
		assertEquals(Set.of(), tape.heard);
		steps.tick(DT, false, true);
		assertEquals(List.of(Clip.GRASS), tape.started, "goes on where it stopped");
		steps.clear();
		assertEquals(Set.of(), tape.heard);
	}

	@Test void whatHappensToTheFloor() {
		FloorEar ear = new FloorEar();
		int[] map = {FloorEar.DOOR, FloorEar.TALL, FloorEar.TALL, FloorEar.SHORT, FloorEar.DOOR, FloorEar.TALL, 0, 0};
		boolean[] seen = {true, true, true, true, false, true, true, true}, plants = new boolean[8];
		plants[6] = plants[7] = true;
		IntPredicate grows = i -> plants[i], near = i -> i != 5;
		assertEquals(Set.of(), ear.listen(floor, map, grows, seen, near), "just arrived");
		map[0] = map[4] = FloorEar.OPEN_DOOR;
		assertEquals(Set.of(FloorEar.Event.OPENED), ear.listen(floor, map, grows, seen, near));
		assertEquals(Set.of(), ear.listen(floor, map, grows, seen, near), "once");
		map[4] = FloorEar.DOOR;
		assertEquals(Set.of(), ear.listen(floor, map, grows, seen, near), "out of sight");
		map[0] = FloorEar.DOOR;
		assertEquals(Set.of(FloorEar.Event.SHUT), ear.listen(floor, map, grows, seen, near));
		map[1] = FloorEar.SHORT;
		assertEquals(Set.of(FloorEar.Event.RUSTLED), ear.listen(floor, map, grows, seen, near));
		map[2] = FloorEar.EMBERS;
		map[5] = FloorEar.SHORT;
		assertEquals(Set.of(), ear.listen(floor, map, grows, seen, near), "burnt, and nobody there");
		plants[6] = false;
		assertEquals(Set.of(FloorEar.Event.RUSTLED), ear.listen(floor, map, grows, seen, near));
		plants[7] = false;
		map[7] = FloorEar.EMBERS;
		assertEquals(Set.of(), ear.listen(floor, map, grows, seen, near), "burnt");
		map[0] = FloorEar.OPEN_DOOR;
		assertEquals(Set.of(), ear.listen(new Object(), map, grows, seen, near), "another floor");
	}

	@Test void itDripsNowAndThen() {
		Drips drips = new Drips(tape, new Random(3));
		float last = 0, least = 99, most = 0;
		int n = 0;
		for (float t = 0; t < 7200; t += DT) {
			drips.tick(DT);
			if (tape.drips.size() == n) continue;
			n = tape.drips.size();
			if (n > 1) {
				least = Math.min(least, t - last - Drips.SECONDS);
				most = Math.max(most, t - last - Drips.SECONDS);
			}
			last = t;
		}
		assertTrue(least > 4.9f && least < 7 && most < 30.1f && most > 28, least + " to " + most);
		assertTrue(tape.drips.stream().anyMatch(f -> f < 0.1f) && tape.drips.stream().anyMatch(f -> f > 0.9f));
	}

	@Test void aPieceOfAWavFile() {
		int rate = 1000, n = 10_000;
		ByteBuffer b = ByteBuffer.allocate(44 + 2 * n).order(ByteOrder.LITTLE_ENDIAN);
		b.put("RIFF".getBytes()).putInt(36 + 2 * n).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1);
		b.putInt(rate).putInt(2 * rate).putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(2 * n);
		for (int i = 0; i < n; i++) b.putShort((short) i);
		ByteBuffer cut = ByteBuffer.wrap(Wave.cut(b.array(), 0.5f, 5, 0.1f)).order(ByteOrder.LITTLE_ENDIAN);
		assertEquals(44 + 10_000, cut.capacity());
		assertEquals(10_000, cut.getInt(40));
		assertEquals(0, (int) cut.getShort(44));
		assertEquals(2500 + 2000, (int) cut.getShort(44 + 2 * 2000));
		assertEquals(0, (int) cut.getShort(44 + 2 * 4999));
		assertEquals(5000 + 2500, (int) ByteBuffer.wrap(Wave.cut(b.array(), 1, 5, 0.1f)).order(ByteOrder.LITTLE_ENDIAN).getShort(44 + 2 * 2500));
		assertThrows(IllegalArgumentException.class, () -> Wave.cut(new byte[100], 0, 1, 0));
	}
}
