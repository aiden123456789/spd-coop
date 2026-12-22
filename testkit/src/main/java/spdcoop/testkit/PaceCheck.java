package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.connection.ConnectionRoom;
import com.watabou.utils.PathFinder;
import java.util.ArrayList;
import spdcoop.api.AttackMode;
import spdcoop.api.Difficulty;
import spdcoop.realtime.Pace;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.Settings;

/** Quick steps when it is quiet, a step per turn with an enemy in the same room or hallway. */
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
		c.mobs(Difficulty.NORMAL, 1f);
		c.mobs(Difficulty.EASY, 3f);
		Settings.difficulty(Difficulty.NORMAL);
		c.places();
		c.hitAndRun();
		c.bosses();
		Settings.difficulty(before);
		RealTime.start(false);
	}

	private void hero() {
		int row = open(1);
		float quiet = walk(row + 3) / 3;
		Rat rat = rat(row + 1 - level.width());
		rat.state = rat.SLEEPING;
		rat.paralysed = 1; // stays asleep, and stays put
		run(0.5f);
		float near = walk(row) / 3;
		int away = find(row);
		if (away < 0) away = level.getTransition(null).cell();
		rat.pos = away;
		float gone = walk(row + 3) / 3;
		r.check("the hero runs when alone and steps once a second with an enemy in the room", near(quiet, 0.15f) && near(near, 1f) && near(gone, 0.15f),
				String.format("%.2f s a tile alone, %.2f with a sleeping rat, %.2f once it is in another room", quiet, near, gone));
		rat.pos = row;
		rat.alignment = Char.Alignment.ALLY;
		boolean ally = !Pace.fighting(hero);
		rat.alignment = Char.Alignment.ENEMY;
		rat.state = rat.PASSIVE;
		r.check("allies and things that only stand there don't slow anyone", ally && !Pace.fighting(hero), "");
	}

	private void mobs(Difficulty d, float want) {
		Settings.difficulty(d);
		int near = 0, far = 0;
		float slow = 0, fast = 0;
		for (int depth = 1; depth <= 4; depth++) {
			int row = open(depth);
			if (find(row) < 0) continue;
			Rat rat = rat(find(row));
			rat.state = rat.HUNTING;
			rat.aggro(hero);
			rat.beckon(hero.pos);
			int last = rat.pos;
			boolean lastNear = false;
			float since = -1;
			for (int i = 0; i < 40 * 90 && !level.adjacent(rat.pos, hero.pos); i++) {
				RealTime.tick();
				if (rat.pos == last) continue;
				// The time between two steps belongs to the place the first one ended in.
				if (since >= 0 && lastNear) { slow += RealTime.world() - since; near++; }
				else if (since >= 0) { fast += RealTime.world() - since; far++; }
				since = RealTime.world();
				last = rat.pos;
				lastNear = Pace.fighting(hero);
			}
		}
		r.check("on " + d + " a rat runs up at 0.3 s a tile and slows to " + want + " s in the hero's room",
				near >= 3 && far >= 8 && Math.abs(slow / near - want) < 0.1f && Math.abs(fast / far - 0.3f) < 0.1f,
				String.format("%.2f s over %d steps, %.2f over %d", slow / near, near, fast / far, far));
	}

	/** Doorways belong to both sides, and hallways count. */
	private void places() {
		int doors = 0, both = 0, halls = 0, inHall = 0, sides = 0, outside = 0;
		for (int depth : new int[] {1, 2, 3, 6, 8, 11, 13, 16, 18, 21}) {
			load(depth);
			Rat rat = rat(hero.pos);
			for (int c = 0; c < level.length(); c++) {
				if (level.map[c] != Terrain.DOOR) continue;
				for (int o : PathFinder.NEIGHBOURS4) {
					if (!level.passable[c + o] || !level.passable[c - o]) continue;
					doors++;
					rat.pos = c;
					hero.pos = c + o;
					if (Pace.fighting(hero)) both++;
					break;
				}
			}
			for (Room room : ((RegularLevel) level).rooms()) {
				if (!(room instanceof ConnectionRoom)) continue;
				int first = -1, last = -1;
				for (int c = 0; c < level.length(); c++) {
					if (!level.passable[c] || !room.inside(level.cellToPoint(c))) continue;
					if (first < 0) first = c;
					last = c;
				}
				if (first == last) continue;
				halls++;
				hero.pos = first;
				rat.pos = last;
				if (Pace.fighting(hero)) inHall++;
				int away = find(first);
				if (away < 0) continue; // sealed off behind a secret door
				sides++;
				rat.pos = away;
				if (!Pace.fighting(hero)) outside++;
			}
		}
		r.check("an enemy in the doorway counts from both sides", doors > 20 && both == doors, both + "/" + doors);
		r.check("an enemy in the same hallway counts, one in a room elsewhere doesn't", halls > 10 && inHall == halls && sides > 10 && outside == sides,
				inHall + "/" + halls + " and " + outside + "/" + sides);
	}

	/** Every hit costs a turn before the hero can step away, so nobody hits and runs for free. */
	private void hitAndRun() {
		int row = open(1);
		hero.belongings.weapon = new Dagger();
		Rat rat = rat(row + 1);
		rat.paralysed = 1;
		run(0.5f);
		click(rat.pos);
		for (int i = 0; i < 80 && Stage.attacks(hero) == 0; i++) RealTime.tick();
		int hunger = turns();
		float hit = RealTime.world();
		int to = row + level.width();
		click(to);
		while (hero.pos != to && RealTime.world() - hit < 5) RealTime.tick();
		float left = RealTime.world() - hit;
		while (!hero.ready && RealTime.world() - hit < 5) RealTime.tick();
		float done = RealTime.world() - hit;
		run(1);
		r.check("a swing and a step away take a turn each", Math.abs(left - 1) < 0.15f && Math.abs(done - 2) < 0.2f && Stage.attacks(hero) == 1,
				String.format("stepped after %.2f s, ready again after %.2f s, %d swing", left, done, Stage.attacks(hero)));
		r.check("the wait costs no food", turns() - hunger <= 2, (turns() - hunger) + " turns of hunger for a swing and a step");
	}

	private void bosses() {
		int ok = 0;
		ArrayList<String> bad = new ArrayList<>();
		for (int depth : new int[] {5, 10, 15, 20, 25}) {
			load(depth);
			int far = -1;
			PathFinder.buildDistanceMap(hero.pos, level.passable, 4);
			for (int c = 0; c < level.length(); c++) if (PathFinder.distance[c] > 0 && PathFinder.distance[c] <= 3 && level.map[c] != Terrain.DOOR) far = c;
			boolean quiet = !Pace.fighting(hero);
			rat(far);
			if (quiet && far >= 0 && Pace.fighting(hero)) ok++;
			else bad.add(depth + " quiet " + quiet + " far " + far + " hero " + hero.pos + " on " + level.map[hero.pos]);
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

	/** The nearest reachable cell in a proper room that has nothing to do with this one, some way off. -1 if there is none. */
	private int find(int cell) {
		RegularLevel l = (RegularLevel) level;
		int at = hero.pos, best = -1;
		hero.pos = cell;
		PathFinder.buildDistanceMap(cell, level.passable);
		int[] d = PathFinder.distance.clone();
		Rat probe = new Rat();
		level.mobs.add(probe);
		for (int c = 0; c < level.length(); c++) {
			if (d[c] == Integer.MAX_VALUE || d[c] < 12 || l.room(c) == null || l.room(c) instanceof ConnectionRoom) continue;
			if (best >= 0 && d[best] <= d[c]) continue;
			probe.pos = c;
			boolean others = level.mobs.size() > 1;
			ArrayList<Mob> all = new ArrayList<>(level.mobs);
			if (others) { level.mobs.clear(); level.mobs.add(probe); }
			boolean same = Pace.fighting(hero);
			if (others) { level.mobs.clear(); level.mobs.addAll(all); }
			if (!same) best = c;
		}
		level.mobs.remove(probe);
		hero.pos = at;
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

	/** Seconds it took to get there and be ready again. */
	private float walk(int cell) {
		float start = RealTime.world();
		click(cell);
		for (int i = 0; i < 400 && !(hero.pos == cell && hero.ready); i++) RealTime.tick();
		return RealTime.world() - start;
	}

	private static void run(float seconds) {
		for (int i = 0, n = Math.round(seconds / RealTime.DT); i < n; i++) RealTime.tick();
	}
}
