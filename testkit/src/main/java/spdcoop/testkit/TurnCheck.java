package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import java.util.ArrayList;
import java.util.List;
import spdcoop.api.Difficulty;
import spdcoop.realtime.Pace;
import spdcoop.realtime.QuickKeys;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtHero;
import spdcoop.realtime.Settings;
import spdcoop.realtime.logic.TurnMeter;
import spdcoop.server.headless.Stage;

/** What the turn circle shows, the walk's end, the switch for the combat pace, and quickslot keys. */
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
		c.switchedOff();
		c.steps();
		c.perGame();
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

	private void switchedOff() {
		Settings.chooseSlowCombat(false);
		int row = open();
		Rat rat = after(rat(row + 5));
		rat.paralysed = 1;
		run(0.3f);
		float start = RealTime.real();
		if (hero.handle(row + 3)) hero.next();
		for (int i = 0; i < 400 && !(hero.pos == row + 3 && hero.ready); i++) RealTime.tick();
		float each = (RealTime.real() - start) / 3;
		boolean off = !Pace.fighting(hero) && !RealTime.showsFight() && Math.abs(RealTime.turnSeconds() - 0.15f) < 1e-3f;
		Settings.chooseSlowCombat(true);
		open();
		after(rat(hero.pos + 5));
		run(0.1f);
		boolean on = Pace.fighting(hero) && RealTime.turnSeconds() < 1;
		r.check("a game started without slow combat stays quick next to an enemy", off && on && Math.abs(each - 0.15f) < 0.05f, String.format("%.2f s a tile, off %s, on %s", each, off, on));
	}

	/** The three ways to play, by how long the hero's and a chasing rat's steps take. */
	private void steps() {
		float[][] want = {{0.15f, 0.3f}, {0.75f, 0.75f}, {0.15f, 0.15f}};
		String[] names = {"Easy", "Normal with slow combat", "Normal without"};
		StringBuilder seen = new StringBuilder();
		boolean ok = true;
		for (int i = 0; i < 3; i++) {
			Settings.chooseDifficulty(i == 0 ? Difficulty.EASY : Difficulty.NORMAL);
			Settings.chooseSlowCombat(i < 2); // on Easy it must not matter
			int row = open();
			float hero = stride(this.hero, () -> { if (this.hero.handle(row + 4)) this.hero.next(); });
			open();
			Rat rat = after(rat(this.hero.pos + 5));
			float mob = stride(rat, () -> rat.paralysed = 0);
			boolean fight = i == 1;
			ok &= Math.abs(mob - want[i][1]) < 0.04f && Pace.fighting(this.hero) == fight;
			// The hero of the first walk was alone, so ask for the step in sight of the rat.
			ok &= Math.abs(hero - 0.15f) < 0.04f && Math.abs(Pace.heroStep(this.hero) * RealTime.turnSeconds() - want[i][0]) < 0.01f;
			seen.append(seen.length() == 0 ? "" : ", ").append(names[i]).append(String.format(": rat %.2f s", mob));
		}
		// Without slow combat, a swing and a bite each take as long as a step.
		int row = open();
		hero.belongings.weapon = new Dagger();
		hero.belongings.weapon.identify();
		Rat rat = after(rat(row + 1));
		rat.paralysed = 0;
		rat.HP = rat.HT = 1_000_000;
		if (hero.handle(rat.pos)) hero.next();
		run(1);
		int mine = Stage.attacks(hero), its = Stage.attacks(rat);
		run(15);
		float swing = 15f / (Stage.attacks(hero) - mine), bite = 15f / (Stage.attacks(rat) - its);
		Settings.chooseDifficulty(Difficulty.NORMAL);
		Settings.chooseSlowCombat(true);
		r.check("on Normal without slow combat everyone attacks as fast as they walk", Math.abs(swing - 0.15f) < 0.03f && Math.abs(bite - 0.15f) < 0.03f,
				String.format("a swing every %.2f s, a bite every %.2f s", swing, bite));
		r.check("Easy outruns enemies, Normal goes by turns or step for step", ok, seen.toString());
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

	private void perGame() {
		int slot = GamesInProgress.curSlot;
		GamesInProgress.curSlot = 1;
		Settings.chooseSlowCombat(false);
		Dungeon.init();
		GamesInProgress.curSlot = 2;
		Settings.chooseSlowCombat(true);
		Dungeon.init();
		boolean second = Settings.slowCombat();
		GamesInProgress.curSlot = 1;
		boolean first = Settings.slowCombat();
		Settings.newGame();
		GamesInProgress.curSlot = slot;
		r.check("each saved game keeps its own slow combat", !first && second, first + " " + second);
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
