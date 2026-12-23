package spdcoop.soundtrack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import spdcoop.soundtrack.Steps.Ground;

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
	private final Object floor = new Object();
	private int pos = 10;

	private void stand(float seconds, Ground on) { for (float t = 0; t < seconds; t += DT) steps.tick(DT, floor, pos, on); }

	private void step(Ground onto) {
		pos++;
		stand(0.2f, onto);
	}

	@Test void theCupsTakeTurnsUntilTheHeroIsOut() {
		stand(3, Ground.WATER);
		assertEquals(Set.of(), tape.heard, "arrived in it, but has not waded yet");
		step(Ground.WATER);
		assertEquals(Set.of(Clip.CUP_OF_ICE), tape.heard);
		stand(30, Ground.WATER);
		assertEquals(List.of(Clip.CUP_OF_ICE, Clip.CUP_OF_ICE_2, Clip.CUP_OF_ICE), tape.started.subList(0, 3));
		int before = tape.started.size();
		step(Ground.OTHER);
		stand(0.3f, Ground.OTHER);
		assertEquals(Set.of(), tape.heard);
		Clip last = tape.started.get(before - 1);
		step(Ground.WATER);
		assertTrue(tape.started.get(before) != last, "the next puddle has the other one");
	}

	@Test void grassStopsWhenATurnGoesByWithoutIt() {
		step(Ground.OTHER);
		for (int i = 0; i < 5; i++) {
			step(Ground.GRASS);
			assertEquals(Set.of(Clip.GRASS), tape.heard);
		}
		step(Ground.OTHER);
		stand(0.3f, Ground.OTHER);
		assertEquals(Set.of(), tape.heard, "walked out of it");
		step(Ground.GRASS);
		stand(0.4f, Ground.GRASS);
		assertEquals(Set.of(Clip.GRASS), tape.heard);
		stand(1, Ground.GRASS);
		assertEquals(Set.of(), tape.heard, "stands still in it");
		assertEquals(List.of(Clip.GRASS), tape.started, "goes on where it stopped");
	}

	@Test void aNewFloorIsQuiet() {
		step(Ground.OTHER);
		step(Ground.WATER);
		for (int i = 0; i < 60; i++) steps.tick(DT, null, -1, Ground.OTHER);
		assertEquals(Set.of(), tape.heard);
		step(Ground.OTHER);
		step(Ground.GRASS);
		steps.clear();
		assertEquals(Set.of(), tape.heard);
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
