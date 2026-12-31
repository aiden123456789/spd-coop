package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.PathFinder;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gauntlet;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Glaive;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar;
import java.lang.reflect.Field;
import java.util.List;
import java.util.ArrayList;
import spdcoop.api.AttackMode;
import spdcoop.api.Difficulty;
import spdcoop.realtime.Pace;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.Settings;
import spdcoop.realtime.ui.CombatBorder;
import spdcoop.server.headless.Stage;

/** Quick steps when it is quiet, a step per turn with an enemy after the hero or in their line of sight. */
final class PaceCheck {
	interface Report { void check(String name, boolean ok, String detail); }
	/** A fresh floor with one hero on it. */
	interface Floors { Hero open(int depth); }

	private final Report r;
	private final Floors floors;
	private Hero hero;
	private Level level;

	private PaceCheck(Report r, Floors floors) {
		this.r = r;
		this.floors = floors;
	}

	static void run(Report r, Floors floors) {
		PaceCheck c = new PaceCheck(r, floors);
		Difficulty before = Settings.difficulty();
		Settings.attackMode(AttackMode.AUTO);
		Settings.difficulty(Difficulty.NORMAL);
		c.hero();
		c.mobs(Difficulty.NORMAL, 0.75f);
		Settings.difficulty(Difficulty.NORMAL);
		c.helpless();
		c.doors();
		c.border();
		c.hitAndRun();
		c.attacks();
		c.bosses();
		Settings.difficulty(before);
		RealTime.start(false);
	}

	private void hero() {
		int row = open(1);
		float alone = walk(row + 3) / 3;
		Rat rat = rat(row + 1 - level.width());
		rat.paralysed = 1; // stays put, whatever it is told to feel
		rat.state = rat.SLEEPING;
		run(0.5f);
		float asleep = walk(row) / 3;
		rat.state = rat.WANDERING;
		float unaware = walk(row + 3) / 3;
		after(rat);
		float fight = walk(row) / 3;
		int seen = rat.pos;
		rat.pos = elsewhere(row);
		float chased = walk(row + 3) / 3;
		rat.state = rat.WANDERING;
		float neither = walk(row) / 3;
		r.check("the hero slows down for an enemy in sight or after them, and runs with neither",
				near(alone, 0.15f) && near(neither, 0.15f) && near(asleep, 0.75f) && near(unaware, 0.75f) && near(chased, 0.75f) && near(fight, 0.75f),
				String.format("seconds a tile: alone %.2f, unaware out of sight %.2f, asleep in sight %.2f, wandering in sight %.2f, hunting out of sight %.2f, hunting in sight %.2f",
						alone, neither, asleep, unaware, chased, fight));

		Buff.prolong(hero, MindVision.class, 20);
		Dungeon.observe();
		boolean felt = hero.fieldOfView[rat.pos] && !Pace.fighting(hero);
		hero.buff(MindVision.class).detach();
		rat.pos = seen;
		Dungeon.observe();
		boolean back = Pace.fighting(hero);
		rat.alignment = Char.Alignment.ALLY;
		boolean ally = !Pace.fighting(hero);
		rat.alignment = Char.Alignment.ENEMY;
		rat.state = rat.PASSIVE;
		boolean statue = !Pace.fighting(hero);
		r.check("mind vision, allies and things that only stand there don't count as in sight", felt && back && ally && statue, felt + " " + back + " " + ally + " " + statue);
	}

	/** The original skips over turns the hero cannot use. Here they go by quickly, unless an enemy is near. */
	private void helpless() {
		int row = open(1);
		float alone = stiff();
		Rat rat = rat(row + 1 - level.width());
		rat.paralysed = 1;
		Dungeon.observe();
		float watched = stiff();
		r.check("paralysis goes by quickly unless an enemy is near", alone > 2 && alone < 3.6f && watched > 7, String.format("alone %.2f s, enemy in sight %.2f s", alone, watched));
	}

	private float stiff() {
		Buff.affect(hero, Paralysis.class, Paralysis.DURATION);
		float start = RealTime.real();
		for (int i = 0; i < 1200 && hero.paralysed > 0; i++) RealTime.tick();
		return RealTime.real() - start;
	}

	/** Makes it hunt the hero. */
	private void after(Mob m) {
		m.aggro(hero);
		m.state = m.HUNTING;
	}

	private void mobs(Difficulty d, float want) {
		Settings.difficulty(d);
		float slow = 0, fast = 0;
		int hunting = 0, roaming = 0;
		for (int depth = 1; depth <= 4; depth++) {
			for (boolean hunts : new boolean[] {true, false}) {
				int row = open(depth);
				int from = find(row);
				if (from < 0) continue;
				Rat rat = rat(from);
				rat.beckon(hero.pos);
				if (hunts) after(rat);
				int last = rat.pos;
				float since = -1;
				for (int i = 0; i < 40 * 90 && !level.adjacent(rat.pos, hero.pos); i++) {
					RealTime.tick();
					if (!hunts && Pace.fighting(hero)) break; // it came into view
					if (rat.pos == last) continue;
					if (since >= 0 && hunts) { slow += RealTime.real() - since; hunting++; }
					else if (since >= 0) { fast += RealTime.real() - since; roaming++; }
					since = RealTime.real();
					last = rat.pos;
				}
			}
		}
		r.check("on " + d + " a rat after the hero steps every " + want + " s from anywhere, and one that isn't runs until it is seen",
				hunting >= 20 && roaming >= 8 && Math.abs(slow / hunting - want) < 0.1f && Math.abs(fast / roaming - 0.3f) < 0.1f,
				String.format("%.2f s over %d steps, %.2f over %d", slow / hunting, hunting, fast / roaming, roaming));
	}

	/** A closed door hides an enemy that is after nobody; the moment it stands in the doorway, the fight is on. */
	private void doors() {
		int doors = 0, hidden = 0, open = 0;
		for (int depth : new int[] {1, 2, 3, 6, 8, 11, 13, 16, 18, 21}) {
			load(depth);
			hero.fieldOfView = level.heroFOV;
			Rat rat = rat(hero.pos);
			rat.state = rat.WANDERING;
			for (int c = 0; c < level.length(); c++) {
				if (level.map[c] != Terrain.DOOR) continue;
				for (int o : new int[] {1, level.width()}) {
					if (!level.passable[c + o] || !level.passable[c - o] || level.losBlocking[c + o] || level.losBlocking[c - o]) continue;
					doors++;
					hero.pos = c + o;
					rat.pos = c - o;
					Dungeon.observe();
					if (!Pace.fighting(hero)) hidden++;
					rat.pos = c;
					Level.set(c, Terrain.OPEN_DOOR);
					Dungeon.observe();
					if (Pace.fighting(hero)) open++;
					Level.set(c, Terrain.DOOR);
					break;
				}
			}
		}
		r.check("a closed door hides an unaware enemy, and the doorway doesn't", doors > 20 && hidden >= doors * 0.95f && open == doors,
				hidden + " and " + open + " of " + doors);
	}

	/** Two blinks in half a second, and none after. */
	private void border() {
		int blinks = 0;
		float before = 0;
		boolean rising = false;
		for (int i = 0; i <= 200; i++) {
			float b = CombatBorder.brightness(0.5f - i * 0.0025f);
			if (b > before + 1e-4f) rising = true;
			else if (rising && b < before - 1e-4f) { blinks++; rising = false; }
			before = b;
		}
		r.check("the red border blinks twice in half a second", blinks == 2 && before < 0.01f && CombatBorder.brightness(0) == 0, blinks + " blinks");
	}

	/** Every hit costs a turn before the hero can step away, so nobody hits and runs for free. */
	private void hitAndRun() {
		int row = open(1);
		hero.belongings.weapon = new Dagger();
		Rat rat = rat(row + 1);
		rat.paralysed = 1;
		after(rat);
		run(0.5f);
		click(rat.pos);
		for (int i = 0; i < 80 && Stage.attacks(hero) == 0; i++) RealTime.tick();
		int hunger = turns();
		float hit = RealTime.real();
		int to = row + level.width();
		click(to);
		while (hero.pos != to && RealTime.real() - hit < 5) RealTime.tick();
		float left = RealTime.real() - hit;
		while (!hero.ready && RealTime.real() - hit < 5) RealTime.tick();
		float done = RealTime.real() - hit;
		run(1);
		r.check("a swing and a step away take 0.75 s each", Math.abs(left - 0.75f) < 0.12f && Math.abs(done - 1.5f) < 0.15f && Stage.attacks(hero) == 1,
				String.format("stepped after %.2f s, ready again after %.2f s, %d swing", left, done, Stage.attacks(hero)));
		int ate = turns() - hunger;
		int away = 0;
		for (int i = 0; i < 30; i++) {
			row = open(1);
			Monk monk = new Monk(); // two punches a turn, so one always lands while the hero waits
			monk.HP = monk.HT = 1_000_000;
			monk.pos = row + 1;
			level.mobs.add(monk);
			Stage.dress(monk);
			Actor.add(monk);
			monk.aggro(hero);
			run(2 + i / 40f);
			click(monk.pos);
			run(2 + i / 23f);
			to = row + level.width();
			click(to);
			run(1.6f);
			if (hero.pos == to) away++;
		}
		r.check("being hit doesn't stop the hero from stepping away", away == 30, away + "/30");
		r.check("the wait costs no food", ate <= 2, ate + " turns of hunger for a swing and a step");
	}

	private static boolean charged(Eye eye) {
		try {
			Field f = Eye.class.getDeclaredField("beamCharged");
			f.setAccessible(true);
			return f.getBoolean(eye);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Attacks and effects follow the same 0.75 s turn. */
	private void attacks() {
		StringBuilder bad = new StringBuilder();
		for (Difficulty d : Difficulty.values()) {
			int turns = d == Difficulty.EASY ? 3 : 1;
			float second = d == Difficulty.EASY ? 1 : 0.75f; // Easy never slows down, so a turn stays a second
			Settings.difficulty(d);
			for (Mob m : new Mob[] {new Rat(), new Monk(), new DM100()}) {
				int row = open(1);
				hero.belongings.weapon = new Dagger();
				hero.belongings.weapon.identify();
				m.HP = m.HT = 1_000_000;
				hero.HP = hero.HT = 1_000_000;
				m.pos = row + 1;
				level.mobs.add(m);
				Stage.dress(m);
				Actor.add(m);
				m.aggro(hero);
				run(1.5f);
				click(m.pos);
				run(1);
				int mine = Stage.attacks(hero), its = Stage.attacks(m);
				run(45);
				float swing = 45f / (Stage.attacks(hero) - mine), bite = 45f / (Stage.attacks(m) - its);
				if (Math.abs(swing - second) > 0.06f) bad.append(" hero ").append(swing);
				float want = second * turns * m.attackDelay();
				if (Math.abs(bite - want) > 0.08f * turns) bad.append(' ').append(d).append(' ').append(m.getClass().getSimpleName()).append(' ').append(bite).append(" not ").append(want);
			}
		}
		Settings.difficulty(Difficulty.NORMAL);
		r.check("swings and bites take turns: 0.75 s on Normal, and on Easy 1 s for the hero and 3 s for enemies", bad.length() == 0, bad.toString());

		// Speeds that are no whole turns, for a hero and for a statue with the same weapon, over 60 turns.
		StringBuilder odd = new StringBuilder();
		for (MeleeWeapon w : new MeleeWeapon[] {new Scimitar(), new Gauntlet(), new Glaive(), new Dagger()}) for (Weapon.Augment how : Weapon.Augment.values()) {
			int at = open(1);
			w.identify();
			w.augment = how;
			hero.STR = 20;
			hero.HP = hero.HT = 1_000_000;
			hero.belongings.weapon = w;
			Statue m = new Statue();
			m.createWeapon(false);
			try {
				Field held = Statue.class.getDeclaredField("weapon");
				held.setAccessible(true);
				held.set(m, w);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
			m.HP = m.HT = 1_000_000;
			m.pos = at + 1;
			level.mobs.add(m);
			Stage.dress(m);
			Actor.add(m);
			m.aggro(hero);
			m.state = m.HUNTING;
			run(1.5f);
			click(m.pos);
			run(1);
			int mine = Stage.attacks(hero), its = Stage.attacks(m);
			run(45);
			float want = 60 / hero.attackDelay();
			if (Math.abs(Stage.attacks(hero) - mine - want) > 1.5f || Math.abs(Stage.attacks(m) - its - want) > 1.5f)
				odd.append(' ').append(w.getClass().getSimpleName()).append(' ').append(how).append(' ').append(Stage.attacks(hero) - mine).append(" and ").append(Stage.attacks(m) - its).append(" not ").append(want);
		}
		r.check("a weapon strikes as often in 60 turns as in the original, in a hero's hands and in a statue's", odd.length() == 0, odd.toString());

		int near = open(1);
		hero.HP = hero.HT = 1_000_000;
		Eye eye = new Eye();
		eye.HP = eye.HT = 1_000_000;
		eye.pos = near + 1;
		level.mobs.add(eye);
		Stage.dress(eye);
		Actor.add(eye);
		eye.aggro(hero);
		eye.state = eye.HUNTING;
		List<Float> charges = new ArrayList<>();
		float since = -1;
		for (int i = 0; i < 1200; i++) {
			run(1 / 40f);
			boolean on = charged(eye);
			if (on && since < 0) since = Actor.now();
			if (!on && since >= 0) {
				charges.add(Actor.now() - since);
				since = -1;
			}
		}
		r.check("an evil eye charges for two turns before its ray, as in the original", charges.size() >= 3 && charges.stream().allMatch(t -> Math.abs(t - 2) < 0.1f), charges.toString());

		int row = open(1);
		Buff.prolong(hero, Light.class, 20);
		run(6);
		float quiet = hero.buff(Light.class).cooldown();
		Rat rat = rat(row + 1);
		rat.paralysed = 1;
		after(rat);
		run(6);
		float fight = quiet - hero.buff(Light.class).cooldown();
		r.check("effects count turns too", near(20 - quiet, 6) && near(fight, 8), String.format("6 s used %.1f turns alone and %.1f in a fight", 20 - quiet, fight));
	}

	private void bosses() {
		int ok = 0;
		ArrayList<String> bad = new ArrayList<>();
		for (int depth : new int[] {5, 10, 15, 20, 25}) {
			load(depth);
			int far = -1;
			hero.fieldOfView = level.heroFOV;
			Dungeon.observe();
			PathFinder.buildDistanceMap(hero.pos, level.passable, 4);
			for (int c = 0; c < level.length(); c++) if (PathFinder.distance[c] > 0 && PathFinder.distance[c] <= 3 && hero.fieldOfView[c] && level.map[c] != Terrain.DOOR) far = c;
			boolean quiet = !Pace.fighting(hero);
			after(rat(far));
			if (quiet && far >= 0 && Pace.fighting(hero)) ok++;
			else bad.add(depth + " quiet " + quiet + " far " + far + " hero " + hero.pos + " seen " + (far >= 0 && hero.fieldOfView[far]));
		}
		r.check("it works on the boss floors too", ok == 5, ok + "/5 " + bad);
	}

	// ---- the stage

	private int turns() { return hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class).hunger(); }

	private static boolean near(float is, float want) { return Math.abs(is - want) <= Math.max(0.05f, want * 0.1f); }

	private void clear() {
		for (Mob m : new ArrayList<>(level.mobs)) Actor.remove(m);
		level.mobs.clear();
	}

	private void load(int depth) {
		hero = floors.open(depth);
		hero.HP = hero.HT = 100_000;
		level = Dungeon.level;
		clear();
	}

	/** Opens a floor with no monsters and puts the hero at the left of four plain cells with room around them. */
	private int open(int depth) {
		load(depth);
		for (int c = 0; c < level.length(); c++) {
			boolean ok = true;
			for (int x = -1; x <= 3 && ok; x++) for (int y = -1; y <= 1 && ok; y++) ok = plain(c + x + y * level.width());
			if (!ok) continue;
			hero.pos = c;
			RealTime.start(true);
			run(0.3f);
			return c;
		}
		throw new IllegalStateException("no open floor");
	}

	private boolean plain(int c) {
		return c > 0 && c < level.length() && level.insideMap(c) && level.passable[c] && !level.avoid[c]
				&& level.map[c] != Terrain.DOOR && level.map[c] != Terrain.HIGH_GRASS && level.heaps.get(c) == null
				&& level.plants.get(c) == null && level.traps.get(c) == null && level.getTransition(c) == null;
	}

	private int elsewhere(int cell) {
		int c = find(cell);
		if (c < 0) throw new IllegalStateException("no open floor");
		return c;
	}

	/** The nearest cell some way off, out of the hero's sight when they stand on {@code cell} or near it. -1 if there is none. */
	private int find(int cell) {
		PathFinder.buildDistanceMap(cell, level.passable);
		int[] d = PathFinder.distance.clone();
		boolean[] seen = new boolean[level.length()], one = new boolean[level.length()];
		int at = hero.pos;
		for (int x = 0; x <= 3; x++) {
			hero.pos = cell + x;
			level.updateFieldOfView(hero, one);
			for (int c = 0; c < one.length; c++) seen[c] |= one[c];
		}
		hero.pos = at;
		int best = -1;
		for (int c = 0; c < level.length(); c++) {
			if (d[c] == Integer.MAX_VALUE || d[c] < 12 || seen[c] || level.getTransition(c) != null) continue;
			if (best < 0 || d[c] < d[best]) best = c;
		}
		return best;
	}

	private Rat rat(int cell) {
		Rat rat = new Rat();
		rat.HP = rat.HT = 10_000;
		rat.pos = cell;
		level.mobs.add(rat);
		Stage.dress(rat);
		Actor.add(rat);
		return rat;
	}

	private void click(int cell) {
		for (int i = 0; i < 80 && !hero.ready; i++) RealTime.tick();
		if (hero.handle(cell)) hero.next();
	}

	/** Seconds it took to get there and be ready again, from the first step on. */
	private float walk(int cell) {
		int from = hero.pos;
		click(cell);
		for (int i = 0; i < 40 && hero.pos == from; i++) RealTime.tick(); // the first step waits for the beat
		float start = RealTime.real();
		for (int i = 0; i < 400 && !(hero.pos == cell && hero.ready); i++) RealTime.tick();
		return RealTime.real() - start;
	}

	private static void run(float seconds) {
		for (int i = 0, n = Math.round(seconds / RealTime.DT); i < n; i++) RealTime.tick();
	}
}
