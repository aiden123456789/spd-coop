package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.GameSettings;
import java.util.ArrayList;
import java.util.List;
import spdcoop.api.Difficulty;
import spdcoop.realtime.Pace;
import spdcoop.realtime.QuickKeys;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtHero;
import spdcoop.realtime.Settings;
import spdcoop.realtime.logic.Beat;
import spdcoop.realtime.logic.TurnMeter;
import spdcoop.server.headless.Stage;

/** What the turn circle shows, the walk's end, both paces, and quickslot keys. */
final class TurnCheck {
	interface Report { void check(String name, boolean ok, String detail); }
	/** A fresh floor with one hero on it. */
	interface Floors { Hero open(int depth); }

	private final Report r;
	private final Floors floors;
	private Hero hero;
	private Level level;

	private TurnCheck(Report r, Floors floors) {
		this.r = r;
		this.floors = floors;
	}

	static void run(Report r, Floors floors) {
		TurnCheck c = new TurnCheck(r, floors);
		c.circle();
		c.rhythm();
		c.together();
		c.steps();
		c.keys();
		RealTime.start(false);
	}

	private void circle() {
		int row = open();
		walk(row + 1, 0.05f);
		boolean runsOn = !RealTime.standsStill(hero);
		run(1);
		after(rat(row + 5));
		boolean free = turn().progress(RealTime.real()) == 1 && RealTime.showsFight();
		walk(row + 2, 0.1f);
		float early = turn().progress(RealTime.real());
		boolean stands = RealTime.standsStill(hero);
		run(0.3f);
		float half = turn().progress(RealTime.real());
		run(0.5f);
		float done = turn().progress(RealTime.real());
		r.check("the turn circle fills up over a step in a fight", free && early > 0 && early < 0.25f && half > early + 0.3f && half < 0.75f && done == 1,
				String.format("free %s, then %.2f, %.2f, %.2f", free, early, half, done));
		r.check("the walk's animation ends with the step in a fight, and runs on when it is quiet", stands && runsOn, stands + " " + runsOn);
	}

	/** Standing still, the hero's beat goes on, in time with what the enemy really does. */
	private void rhythm() {
		int row = open();
		Rat rat = after(rat(row + 1));
		rat.paralysed = 0;
		run(1);
		int beats = 0, stuck = 0, bites = Stage.attacks(rat), at = 0;
		float mine = RealTime.heroBeat(), late = 0;
		StringBuilder off = new StringBuilder();
		for (int i = 0; i < 600; i++) {
			float before = RealTime.heroBeat();
			RealTime.tick();
			float now = RealTime.heroBeat();
			if (now < mine) beats++;
			stuck = now == mine ? stuck + 1 : 0;
			late = Math.max(late, stuck);
			mine = now;
			if (Stage.attacks(rat) == bites) continue;
			bites = Stage.attacks(rat);
			at++;
			// It starts over with the bite, give or take one step of the clock.
			if (before < 0.9f && before > 0.04f || RealTime.heroBeat() > 0.08f) off.append(String.format(" %.2f>%.2f", before, RealTime.heroBeat()));
		}
		r.check("standing still in a fight the turn circle keeps the beat", late == 0 && beats >= 19 && beats <= 21, beats + " beats in 15 s, still for " + (int) late);
		r.check("the turn circle starts over as the enemy bites", at >= 19 && off.length() == 0, at + " bites" + off);

		row = open();
		Rat asleep = rat(row + 5);
		asleep.paralysed = 0;
		asleep.state = asleep.SLEEPING; // and looked at right away, before it can wake up
		boolean none = Pace.fighting(hero) && Pace.foe(hero) == null;
		Rat far = after(rat(row + 4)), near = after(rat(row + 2));
		RealTime.tick();
		boolean closest = Pace.foe(hero) == near;
		((RtHero) hero).spdcoop$current(far.id());
		boolean chosen = Pace.foe(hero) == far;
		r.check("the host sends the beat of the enemy the hero fights, else the closest that is after them", none && closest && chosen, none + " " + closest + " " + chosen);
	}

	/** Whatever moment the player picks, what they do and what every enemy does happens on the same beat. */
	private void together() {
		int hits = 0, bites = 0, steps = 0, chases = 0, worstWait = 0;
		StringBuilder off = new StringBuilder();
		for (int n = 0; n < 24; n++) {
			int row = open();
			hero.belongings.weapon = new Dagger();
			hero.belongings.weapon.identify();
			hero.pos = row + 3;
			Dungeon.observe();
			Rat[] rats = {rat(row + 4), rat(row + 5)};
			for (int i = 0; i < 2; i++) {
				rats[i].aggro(hero);
				rats[i].state = rats[i].HUNTING;
				run((1 + n * (i + 3) % 13) / 40f); // each starts at a moment of its own
				rats[i].paralysed = 0;
			}
			run(2.5f + n / 40f);
			if (hero.handle(rats[0].pos)) hero.next();
			int first = 0;
			while (Stage.attacks(hero) == 0 && first < 80) { RealTime.tick(); first++; }
			worstWait = Math.max(worstWait, first);
			int[] was = {Stage.attacks(hero), Stage.attacks(rats[0]), Stage.attacks(rats[1])};
			int[] at = {hero.pos, rats[0].pos, rats[1].pos};
			run(1);
			for (int i = 0; i < 3; i++) at[i] = (i == 0 ? hero : rats[i - 1]).pos;
			for (int i = 0; i < 3; i++) was[i] = Stage.attacks(i == 0 ? hero : rats[i - 1]);
			for (int t = 0; t < 400; t++) {
				if (t == 200 + n && hero.handle(row)) hero.next(); // walk away: they follow, step for step
				RealTime.tick();
				float phase = Beat.phase(RealTime.world());
				for (int i = 0; i < 3; i++) {
					Char c = i == 0 ? hero : rats[i - 1];
					boolean hit = Stage.attacks(c) != was[i], step = c.pos != at[i];
					if (!hit && !step) continue;
					was[i] = Stage.attacks(c);
					at[i] = c.pos;
					if (step) steps++;
					if (step && i > 0) chases++;
					else if (i == 0) hits++;
					else bites++;
					// The clock moves a thirtieth of a turn at a time.
					if (phase > (i == 0 && step ? 0.3f : 0.07f)) off.append(String.format(" %d:%s%s %.2f", n, i == 0 ? "hero" : "rat", step ? " step" : "", phase));
				}
			}
		}
		r.check("the hero's and the enemies' turns happen together", off.length() == 0 && hits > 100 && bites > 200 && chases >= 40,
				hits + " hits, " + bites + " bites, " + steps + " steps, " + chases + " of them chasing" + (off.length() > 300 ? off.substring(0, 300) : off));
		int row = open();
		hero.belongings.weapon = new Greatsword(); // far too heavy
		hero.belongings.weapon.identify();
		Rat rat = after(rat(row + 1));
		rat.paralysed = 0;
		rat.HP = rat.HT = 1_000_000;
		float delay = hero.attackDelay();
		if (hero.handle(rat.pos)) hero.next();
		for (int i = 0; i < 80 && Stage.attacks(hero) == 0; i++) RealTime.tick();
		int swings = 0, late = 0, before = Stage.attacks(hero);
		float began = RealTime.world(), last = began;
		for (int i = 0; i < 40 * 90; i++) {
			RealTime.tick();
			if (Stage.attacks(hero) == before) continue;
			before = Stage.attacks(hero);
			swings++;
			last = RealTime.world();
			if (Beat.phase(last) > 0.07f) late++;
		}
		float each = (last - began) / swings;
		r.check("a weapon that is too heavy stays on the beat and is as slow as it should be", late == 0 && Math.abs(each / delay - 1) < 0.05f,
				String.format("%d swings, %d off the beat, %.2f turns each of %.2f", swings, late, each, delay));
		r.check("a click waits no longer than for the next beat", worstWait <= 31, String.format("%.2f s", worstWait * RealTime.DT));
	}

	/** How long a chasing rat's steps take, and the hero's in its sight. A choice stored by an older version changes nothing. */
	private void steps() {
		StringBuilder seen = new StringBuilder();
		boolean ok = true;
		for (Difficulty d : Difficulty.values()) {
			Settings.chooseDifficulty(d);
			boolean fight = d == Difficulty.NORMAL;
			open();
			GameSettings.put("spdcoop_slow_combat", false);
			GameSettings.put("spdcoop_slow_combat_" + GamesInProgress.curSlot, false);
			Rat rat = after(rat(hero.pos + 5));
			float mob = stride(rat, () -> rat.paralysed = 0);
			float mine = Pace.heroStep(hero) * RealTime.turnSeconds();
			ok &= Pace.fighting(hero) == fight && Math.abs(mob - (fight ? 0.75f : 0.3f)) < 0.04f && Math.abs(mine - (fight ? 0.75f : 0.15f)) < 0.01f;
			seen.append(d).append(String.format(": hero %.2f s, rat %.2f s; ", mine, mob));
		}
		Settings.chooseDifficulty(Difficulty.NORMAL);
		r.check("Normal always goes by turns in a fight, and Easy never does", ok, seen.toString());
	}

	/** Seconds between two steps of {@code c}, the first pause left out. */
	private float stride(Char c, Runnable go) {
		go.run();
		int last = c.pos, steps = 0;
		float first = 0, now = 0;
		for (int i = 0; i < 400 && steps < 4; i++) {
			RealTime.tick();
			if (c.pos == last) continue;
			last = c.pos;
			now = RealTime.real();
			if (steps++ == 0) first = now;
		}
		return steps < 2 ? -1 : (now - first) / (steps - 1);
	}

	private void keys() {
		int row = open();
		List<Integer> used = new ArrayList<>();
		boolean toolbar = !QuickKeys.key(0, true) && !QuickKeys.key(0, false);
		// A long walk, and a key on the way.
		if (hero.handle(row + 4)) hero.next();
		RealTime.tick();
		boolean taken = QuickKeys.key(2, true);
		int when = -1;
		for (int i = 0; i < 80; i++) {
			RealTime.tick();
			QuickKeys.frame(RealTime.DT, used::add);
			if (when < 0 && !used.isEmpty()) {
				when = hero.pos - row;
				hero.spendAndNext(1); // whatever it was keeps the hero busy, with the key still down
				RealTime.tick();
				QuickKeys.key(2, false);
			}
		}
		r.check("a quickslot key pressed on the way stops the hero and is used once", toolbar && taken && used.equals(List.of(2)) && when >= 1 && when <= 2 && hero.pos == row + when,
				toolbar + " " + taken + ", used " + used + " after " + when + " tiles");

		// Down while free, up while busy.
		run(1.5f);
		used.clear();
		boolean down = !QuickKeys.key(1, true);
		hero.spendAndNext(1);
		RealTime.tick();
		QuickKeys.key(1, false);
		for (int i = 0; i < 80; i++) {
			RealTime.tick();
			QuickKeys.frame(RealTime.DT, used::add);
		}
		r.check("a key let go of too late still counts", down && used.equals(List.of(1)), "used " + used);
	}

	// ---- the stage

	private TurnMeter turn() { return ((RtHero) hero).spdcoop$turn(); }

	private void walk(int cell, float seconds) {
		if (hero.handle(cell)) hero.next();
		run(seconds);
	}

	/** Opens a floor with no monsters and puts the hero at the left of six plain cells in a line. */
	private int open() {
		hero = floors.open(3);
		hero.HP = hero.HT = 100_000;
		level = Dungeon.level;
		for (Mob m : new ArrayList<>(level.mobs)) Actor.remove(m);
		level.mobs.clear();
		for (int c = 0; c < level.length(); c++) {
			boolean ok = true;
			for (int x = 0; x <= 5 && ok; x++) ok = plain(c + x);
			if (!ok) continue;
			hero.pos = c;
			RealTime.start(true);
			run(0.3f);
			return c;
		}
		throw new IllegalStateException("no open floor");
	}

	private boolean plain(int c) {
		return c > 0 && c < level.length() && level.insideMap(c) && level.passable[c] && !level.avoid[c] && !level.losBlocking[c]
				&& level.map[c] != Terrain.DOOR && level.heaps.get(c) == null
				&& level.plants.get(c) == null && level.traps.get(c) == null && level.getTransition(c) == null;
	}

	private Rat rat(int cell) {
		Rat rat = new Rat();
		rat.HP = rat.HT = 10_000;
		rat.pos = cell;
		rat.paralysed = 1;
		level.mobs.add(rat);
		Stage.dress(rat);
		Actor.add(rat);
		return rat;
	}

	/** Makes it hunt the hero. It stays where it is. */
	private Rat after(Rat rat) {
		rat.aggro(hero);
		rat.state = rat.HUNTING;
		run(0.5f); // an enemy coming into view interrupts the hero
		return rat;
	}

	private static void run(float seconds) {
		for (int i = 0, n = Math.round(seconds / RealTime.DT); i < n; i++) RealTime.tick();
	}
}
