package spdcoop.soundtrack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ItemSoundsTest {
	private final List<String> heard = new ArrayList<>();
	private final Reading reading = new Reading(() -> heard.add("scroll"), 1);

	private void run(float seconds) { for (float t = 0; t < seconds; t += 0.02f) reading.tick(0.02f); }
	private boolean sound(String s) { return reading.waits(() -> heard.add(s)); }

	@Test void theScrollComesFirstWhicheverWayRoundTheyArrive() {
		assertTrue(sound("magic"));
		run(0.02f);
		reading.reads();
		run(0.9f);
		assertEquals(List.of("scroll"), heard);
		run(0.2f);
		assertEquals(List.of("scroll", "magic"), heard);
		reading.reads();
		run(0.02f);
		assertTrue(sound("lullaby"));
		run(0.9f);
		assertEquals(3, heard.size());
		run(0.2f);
		assertEquals("lullaby", heard.get(3));
	}

	@Test void withoutAScrollItIsHeardAtOnce() {
		assertTrue(sound("stone"));
		run(0.1f);
		assertEquals(List.of("stone"), heard);
		reading.reads();
		run(0.5f);
		assertFalse(sound("bomb"), "in the middle of a scroll, but not its own");
		run(1);
		assertEquals(List.of("stone", "scroll"), heard);
	}

	@Test void puttingOnAndTakingOff() {
		Worn worn = new Worn();
		Object hero = new Object();
		String sword = new String("sword"), axe = new String("axe"), ring = new String("ring");
		assertFalse(worn.look(hero, List.of(sword, axe, ring), sword, null), "just loaded");
		assertFalse(worn.look(hero, List.of(sword, axe, ring), sword, null));
		assertTrue(worn.look(hero, List.of(axe, sword, ring), axe, null));
		assertFalse(worn.look(hero, List.of(axe, sword, ring), axe, null), "once");
		assertTrue(worn.look(hero, List.of(axe, ring, sword), axe, ring));
		assertFalse(worn.look(hero, List.of(ring, axe, sword), ring, axe), "changed places");
		assertTrue(worn.look(hero, List.of(axe, ring, sword), null, ring), "taken off");
		assertTrue(worn.look(hero, List.of(axe, sword), null, null), "dropped");
		assertFalse(worn.look(hero, List.of(axe, sword), null, null));
		worn.look(hero, List.of(axe, sword), axe, null);
		assertFalse(worn.look(hero, List.of("new armor", sword), "new armor", null), "transformed");
		assertFalse(worn.look(new Object(), List.of(sword), sword, null), "another hero");
	}
}
