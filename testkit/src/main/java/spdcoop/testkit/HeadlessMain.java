package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gauntlet;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Glaive;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.utils.PathFinder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.spongepowered.asm.mixin.MixinEnvironment;
import spdcoop.api.Balance;
import spdcoop.testkit.mixin.ActorAccess;

/** Plays the game's own rules without a window. Exits with an error if any check fails. */
public final class HeadlessMain {
	private static int failures;

	private HeadlessMain() {}

	public static void main(String[] args) {
		// Loads every class any mod patches, so a patch that no longer fits fails here.
		MixinEnvironment.getCurrentEnvironment().audit();
		check("every patch applies", true, "");
		Balance b = Balance.get();
		check("balance numbers load", b.heroStep() > 0 && b.enemyAttack("Rat") > 0 && b.enemyWindup() > 0,
				"hero step " + b.heroStep() + " s, rat attack " + b.enemyAttack("Rat") + " s");
		Stage.boot();
		GamesInProgress.selectedClass = HeroClass.WARRIOR;
		floors();
		turns(Integer.getInteger("spdcoop.runs", 100));
		realTime(Integer.getInteger("spdcoop.rooms", 20));
		weapons();
		System.out.println(failures == 0 ? "HEADLESS CHECK PASSED" : "HEADLESS CHECK FAILED: " + failures);
		System.exit(failures == 0 ? 0 : 1);
	}

	private static void check(String name, boolean ok, String detail) {
		if (!ok) failures++;
		System.out.printf("%-4s %s%s%n", ok ? "ok" : "FAIL", name, detail.isEmpty() ? "" : " (" + detail + ")");
	}

	private static void floors() {
		Dungeon.seed = 12345;
		Dungeon.init();
		int made = 0;
		Map<String, Integer> errors = new TreeMap<>();
		for (int depth = 1; depth <= 26; depth++) {
			Dungeon.depth = depth;
			Dungeon.branch = 0;
			try {
				Dungeon.newLevel();
				made++;
			} catch (RuntimeException e) {
				note(errors, e);
			}
		}
		check("all 26 floors generate", made == 26, made + " made" + show(errors));
	}

	/** Two heroes take normal turns on one floor and fight what they see. */
	private static void turns(int runs) {
		int finished = 0;
		Map<String, Integer> errors = new TreeMap<>();
		for (int r = 0; r < runs; r++) {
			try {
				List<Hero> heroes = room(1000 + r, 1 + r % 4, 2, 200);
				for (int i = 0; i < 4000 && heroes.stream().allMatch(Hero::isAlive); i++) {
					Actor next = earliest(Float.MAX_VALUE);
					if (next == null) break;
					if (act(next, heroes) && next instanceof Hero h && h.curAction == null) fightOrRest(h);
				}
				finished++;
			} catch (RuntimeException e) {
				note(errors, e);
			}
		}
		check("two heroes share turn-based floors", finished == runs, finished + "/" + runs + show(errors));
	}

	private static void fightOrRest(Hero h) {
		Level level = Dungeon.level;
		Mob near = null;
		for (Mob m : level.mobs) {
			if (m.isAlive() && m.alignment == Char.Alignment.ENEMY && level.heroFOV[m.pos]
					&& (near == null || level.distance(h.pos, m.pos) < level.distance(h.pos, near.pos))) near = m;
		}
		if (near != null && level.adjacent(h.pos, near.pos)) h.curAction = new HeroAction.Attack(near);
		else h.rest(false);
	}

	/** Five idle heroes on one floor for a minute of 40-steps-a-second time. */
	private static void realTime(int rooms) {
		int finished = 0;
		Map<String, Integer> errors = new TreeMap<>();
		for (int r = 0; r < rooms; r++) {
			try {
				List<Hero> heroes = room(5000 + r, 2 + r % 3, 5, 500);
				for (int tick = 1; tick <= 40 * 60; tick++) step(tick / 40f, heroes);
				finished++;
			} catch (RuntimeException e) {
				note(errors, e);
			}
		}
		check("five heroes share real-time floors", finished == rooms, finished + "/" + rooms + show(errors));
	}

	private static void weapons() {
		for (MeleeWeapon w : new MeleeWeapon[] {new Dagger(), new Scimitar(), new Gauntlet(), new Glaive()}) {
			w.identify();
			List<Hero> heroes = room(4242, 1, 1, 100_000);
			Level level = Dungeon.level;
			Hero hero = heroes.get(0);
			for (Mob m : new ArrayList<>(level.mobs)) Actor.remove(m);
			level.mobs.clear();
			hero.STR = 20;
			hero.belongings.weapon = w;
			Rat rat = new Rat();
			rat.HP = rat.HT = 100_000;
			for (int o : PathFinder.NEIGHBOURS8) {
				if (level.passable[hero.pos + o]) {
					rat.pos = hero.pos + o;
					break;
				}
			}
			level.mobs.add(rat);
			new Stage.Sprite(rat);
			Actor.add(rat);
			for (int tick = 1; tick <= 40 * 30; tick++) {
				if (hero.curAction == null) hero.curAction = new HeroAction.Attack(rat);
				step(tick / 40f, heroes);
			}
			int swings = ((Stage.Sprite) hero.sprite).attacks;
			float want = 30 / w.delayFactor(hero);
			check(w.getClass().getSimpleName() + " keeps its speed in real time", Math.abs(swings - want) <= 1.5f,
					swings + " swings in 30 s, expected about " + Math.round(want));
		}
	}

	private static List<Hero> room(long seed, int depth, int count, int health) {
		Actor.clear();
		Dungeon.seed = seed;
		Dungeon.init();
		Dungeon.depth = depth;
		Dungeon.branch = 0;
		Level level = Dungeon.newLevel();
		Stage.enter(level);
		List<Hero> heroes = new ArrayList<>(List.of(Dungeon.hero));
		int door = level.getTransition(null).cell();
		Dungeon.hero.pos = door;
		for (int o : PathFinder.NEIGHBOURS8) {
			if (heroes.size() == count) break;
			if (!level.passable[door + o] || level.findMob(door + o) != null) continue;
			Hero h = new Hero();
			Dungeon.hero = h;
			h.live();
			HeroClass.MAGE.initHero(h);
			h.pos = door + o;
			heroes.add(h);
		}
		Dungeon.hero = heroes.get(0);
		Actor.init();
		for (Hero h : heroes) {
			h.HP = h.HT = health;
			if (h != heroes.get(0)) Actor.add(h);
		}
		Stage.dress(level, heroes);
		for (Mob m : level.mobs) if (m.alignment == Char.Alignment.ENEMY) m.beckon(door);
		return heroes;
	}

	private static void step(float clock, List<Hero> heroes) {
		for (int i = 0; i < 5000; i++) {
			Actor next = earliest(clock);
			if (next == null) return;
			if (act(next, heroes) && next instanceof Hero) ((ActorAccess) next).spdcoop$time(clock + 0.025f);
		}
		throw new IllegalStateException("time stopped moving");
	}

	private static Actor earliest(float limit) {
		Actor next = null;
		float best = limit;
		for (Actor a : ActorAccess.spdcoop$all()) {
			float t = ((ActorAccess) a).spdcoop$time();
			if (t < best || t == best && (next == null || a.actPriority() > next.actPriority())) {
				best = t;
				next = a;
			}
		}
		return next;
	}

	/** Runs one actor with "the hero" set to the one its code is about. True if it used no time. */
	private static boolean act(Actor next, List<Hero> heroes) {
		ActorAccess a = (ActorAccess) next;
		float before = a.spdcoop$time();
		ActorAccess.spdcoop$now(before);
		ActorAccess.spdcoop$current(next);
		Dungeon.hero = heroFor(next, heroes);
		a.spdcoop$act();
		return a.spdcoop$time() == before;
	}

	private static Hero heroFor(Actor a, List<Hero> heroes) {
		if (a instanceof Hero h) return h;
		if (a instanceof Buff b && b.target instanceof Hero h) return h;
		Hero best = heroes.get(0);
		if (a instanceof Char c) {
			Level level = Dungeon.level;
			for (Hero h : heroes) {
				if (h.isAlive() && (!best.isAlive() || level.distance(c.pos, h.pos) < level.distance(c.pos, best.pos))) best = h;
			}
		}
		return best;
	}

	private static void note(Map<String, Integer> errors, Throwable e) {
		while (e.getCause() != null) e = e.getCause();
		StringBuilder at = new StringBuilder(e.getClass().getSimpleName() + " " + e.getMessage());
		int shown = 0;
		for (StackTraceElement s : e.getStackTrace()) {
			if (s.getClassName().startsWith("java.")) continue;
			if (++shown > 4) break;
			at.append(" < ").append(s.getFileName()).append(':').append(s.getLineNumber());
		}
		errors.merge(at.toString(), 1, Integer::sum);
	}

	private static String show(Map<String, Integer> errors) {
		StringBuilder s = new StringBuilder();
		errors.forEach((k, v) -> s.append("\n       ").append(v).append("x ").append(k));
		return s.toString();
	}
}
