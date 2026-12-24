package spdcoop.soundtrack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

	@Test void doorsAndPickingUpAreTheQuietest() {
		assertEquals(0.316f, Loudness.heard(0.5f), 0.005f, "half as loud is 10 dB less");
		for (String quiet : List.of("door_open.ogg", "door_shut.ogg", "door_unlock.ogg", "item_pickup.ogg", "key_pickup.ogg", "dew_pickup.ogg")) assertEquals(0.62f, Loudness.of(quiet), 0.005f, quiet);
		for (String usual : List.of("hit_blunt.ogg", "chest_open.ogg", "eating.ogg")) assertEquals(0.763f, Loudness.of(usual), 0.005f, usual);
		assertEquals(0.763f * Loudness.heard(0.392f), Loudness.of("cave_dripping.ogg"), 0.005f);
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

	@Test void whatIsPutDownIsHeardAsItLands() {
		Drops drops = new Drops(heard::add);
		assertFalse(drops.lands(), "thrown, or left by an enemy");
		drops.dropped("scroll");
		for (int i = 0; i < 20; i++) drops.tick(0.02f);
		assertEquals(List.of(), heard, "still falling");
		assertTrue(drops.lands());
		assertEquals(List.of("scroll"), heard);
		assertFalse(drops.lands(), "the next one was thrown");
		drops.dropped("thud"); // onto other items, in a network game: nothing falls
		for (int i = 0; i < 24; i++) drops.tick(0.02f);
		assertEquals(List.of("scroll", "thud"), heard);
		assertTrue(drops.lands(), "a little late, and not heard twice");
		assertEquals(2, heard.size());
		drops.dropped("metal");
		drops.dropped("potion");
		assertEquals(List.of("scroll", "thud", "metal"), heard);
		drops.clear();
		for (int i = 0; i < 50; i++) drops.tick(0.02f);
		assertEquals(3, heard.size());
		for (String file : List.of("drop_scroll.ogg", "drop_potion.ogg", "drop_metal.ogg", "drop_thud.ogg", "drop_seed.ogg", Blows.BLUNT, Blows.PUNCTURE, Blows.SNEAK,
				"item_pickup.ogg", "key_pickup.ogg", "dew_pickup.ogg", "fall_damage.ogg", "wet_footsteps.ogg", "cave_dripping.ogg", "seed_blooming.ogg")) assertNotNull(Drops.class.getResource("/spdcoop/soundtrack/" + file), file);
	}

	@Test void hitsSoundSharpOrBluntAndOnlyOnce() {
		Blows blows = new Blows(heard::add);
		Runnable strong = () -> heard.add("strong");
		assertTrue(blows.hit(false, false));
		blows.tick(1);
		assertTrue(blows.hit(true, false));
		blows.tick(1);
		assertTrue(blows.strong(strong)); // a sneak attack: first the strong sound, then the hit
		assertTrue(blows.hit(false, false));
		blows.tick(1);
		assertTrue(blows.hit(true, false)); // an arrow: the other way round
		blows.tick(0.125f);
		assertTrue(blows.strong(strong));
		blows.tick(1);
		blows.sneak();
		assertTrue(blows.strong(strong));
		assertTrue(blows.hit(true, true));
		blows.tick(1);
		assertTrue(blows.hit(true, true), "the next stab is no sneak attack");
		blows.tick(1);
		blows.sharp();
		assertTrue(blows.hit(false, false));
		blows.tick(1);
		assertEquals(List.of(Blows.BLUNT, Blows.PUNCTURE, Blows.BLUNT, Blows.PUNCTURE, Blows.SNEAK, Blows.PUNCTURE, Blows.PUNCTURE), heard);
	}

	@Test void magicKeepsItsSounds() {
		Blows blows = new Blows(heard::add);
		blows.magic();
		assertFalse(blows.hit(true, true), "the holy lance");
		blows.tick(1);
		assertTrue(blows.strong(() -> heard.add("strong")));
		assertEquals(List.of(), heard);
		blows.tick(0.3f);
		assertEquals(List.of("strong"), heard, "nothing was hit with it");
		blows.spell();
		blows.tick(0.4f);
		blows.hit(false, false);
		assertFalse(blows.strong(() -> { }), "smite");
	}

	private static final float FRAME = 1 / 60f;
	private final Exchange fight = new Exchange();
	private float clock;

	private void pass(float seconds) {
		for (float t = 0; t < seconds; t += FRAME) {
			clock += FRAME;
			fight.tick(FRAME);
		}
	}

	private void blow(String who) {
		fight.swings(who.equals("me"));
		fight.sound(() -> heard.add(who + " " + Math.round(clock * 10) / 10f));
	}

	@Test void onesOwnBlowComesFirstThenTheOthers() {
		blow("rat");
		blow("me");
		blow("crab");
		assertEquals(List.of("me 0.0"), heard, "whoever was first");
		pass(0.75f);
		assertEquals(List.of("me 0.0", "rat 0.2", "crab 0.3"), heard);
	}

	@Test void aLateBlowOfOnesOwnStillComesFirst() {
		blow("me");
		pass(0.75f);
		heard.clear();
		blow("rat");
		pass(0.17f); // the last moment for striking in the same turn
		assertEquals(List.of(), heard);
		blow("me");
		pass(0.5f);
		assertEquals(2, heard.size());
		assertTrue(heard.get(0).startsWith("me") && heard.get(1).startsWith("rat"), heard.toString());
	}

	@Test void whoeverDoesNotHitBackHearsItAtOnce() {
		pass(5);
		blow("rat");
		pass(0.05f);
		assertEquals(1, heard.size());
		fight.clear();
		fight.sound(() -> heard.add("trap"));
		assertEquals(2, heard.size(), "nobody's swing");
	}

	@Test void aCrowdIsHeardWithinTheTurn() {
		blow("me");
		for (int i = 0; i < 8; i++) blow("rat");
		pass(0.75f);
		assertTrue(heard.size() >= 8, heard.toString());
	}
}
