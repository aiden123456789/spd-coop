package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE;
import com.watabou.utils.Callback;
import java.util.ArrayList;
import java.util.List;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.Shots;
import spdcoop.server.headless.Stage;

/** A real wand fired at an enemy who is walking, with the time a bolt needs to get there. */
final class ShotCheck {
	interface Report { void check(String name, boolean ok, String detail); }
	/** A fresh floor with one hero on it. */
	interface Floors { Hero open(int depth); }

	/** How long a bolt is in the air over five tiles. */
	private static final float FLIGHT = 0.4f;
	private static final int SHOTS = 30;

	private final Report r;
	private final Floors floors;
	private Hero hero;
	private Level level;

	private ShotCheck(Report r, Floors floors) {
		this.r = r;
		this.floors = floors;
	}

	static void run(Report r, Floors floors) {
		ShotCheck c = new ShotCheck(r, floors);
		c.moving();
		c.holding();
		c.clicking();
		c.passing();
		RealTime.start(false);
	}

	private void moving() {
		int before = hits(false), now = hits(true);
		r.check("a wand always hits an enemy walking at the hero", now == SHOTS && before < SHOTS,
				now + "/" + SHOTS + ", where " + before + " would hit if time went on while the bolt flies");
	}

	/** Fires at a rat on its way, at a different moment of its stride each time. */
	private int hits(boolean hold) {
		int hits = 0;
		for (int i = 0; i < SHOTS; i++) {
			int row = open(3);
			Rat rat = rat(row + 5);
			run(0.05f + i * 0.025f);
			WandOfMagicMissile wand = new WandOfMagicMissile();
			wand.execute(hero, ""); // tells the wand who holds it
			Ballistica shot = new Ballistica(hero.pos, rat.pos, Ballistica.MAGIC_BOLT);
			int hp = rat.HP;
			Callback land = () -> {
				wand.onZap(shot);
				hero.spendAndNext(1);
			};
			hero.busy();
			if (hold) land = Shots.launched(land);
			run(FLIGHT);
			land.call();
			if (rat.HP < hp) hits++;
		}
		return hits;
	}

	private void holding() {
		int row = open(3);
		Rat rat = rat(row + 5);
		run(0.1f);
		// An enemy's bolt, while the hero is free to act.
		Callback theirs = Shots.launched(() -> { });
		int from = rat.pos;
		run(1);
		boolean walks = rat.pos != from;
		theirs.call();

		boolean[] landed = {false};
		hero.busy();
		Callback mine = Shots.launched(() -> { landed[0] = true; hero.spendAndNext(1); });
		from = rat.pos;
		run(1.5f);
		boolean held = rat.pos == from;
		mine.call();
		run(1);
		boolean goes = rat.pos != from && landed[0];
		r.check("time holds for the hero's own shot only, and goes on as it lands", walks && held && goes, walks + " " + held + " " + goes);

		open(3);
		rat = rat(hero.pos + 5);
		run(0.1f);
		hero.busy();
		Shots.launched(() -> { }); // never lands
		from = rat.pos;
		run(4);
		r.check("a shot that never lands doesn't stop the game", rat.pos != from, "");
	}

	private void clicking() {
		int row = open(3);
		Rat rat = rat(row + 5);
		int from = rat.pos;
		for (int i = 0; i < 200 && rat.pos == from; i++) RealTime.tick();
		boolean just = rat.pos != from && Shots.follow(from) == rat.pos;
		rat.paralysed = 1;
		run(0.5f);
		r.check("a click on the cell an enemy just left means the enemy, for a moment", just && Shots.follow(from) == from, just + " " + (Shots.follow(from) == from));
	}

	/** The hero, a friend two cells on, and a rat three cells behind the friend. */
	private void passing() {
		int row = open(3);
		int friendAt = row + 2, foe = row + 5;
		Hero friend = friend(friendAt);
		Rat rat = rat(foe);
		rat.paralysed = 1;
		int thrown = new Dart().throwPos(hero, foe), item = new Item().throwPos(hero, foe), zapped = new WandOfMagicMissile().targetingPos(hero, foe);
		int back = new Ballistica(foe, row, Ballistica.PROJECTILE).collisionPos;
		int aimed = new Item().throwPos(hero, friendAt), beyond = new Ballistica(row, row + 1, Ballistica.MAGIC_BOLT).collisionPos;
		r.check("what a hero throws or zaps goes past another player and hits the enemy", thrown == foe && item == foe && zapped == foe && beyond == foe,
				thrown - row + " " + (item - row) + " " + (zapped - row) + " " + (beyond - row));
		r.check("an enemy's shot is still stopped by a player, and so is one aimed at them", back == friendAt && aimed == friendAt, back - row + " " + (aimed - row));

		int hp = friend.HP, foeHp = rat.HP;
		WandOfDisintegration beam = new WandOfDisintegration();
		beam.execute(hero, "");
		beam.onZap(new Ballistica(row, foe, beam.collisionProperties(foe)));
		boolean spared = friend.HP == hp && rat.HP < foeHp;
		ConeAOE fire = new ConeAOE(new Ballistica(row, foe, Ballistica.WONT_STOP), 6, 60, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID | Ballistica.IGNORE_SOFT_SOLID);
		spared &= !fire.cells.contains(friendAt) && fire.cells.contains(foe);
		r.check("beams and fire spare another player on their way", spared, hp - friend.HP + " and " + (foeHp - rat.HP));

		friend.pos = row + 4;
		int blink = new StoneOfBlink().throwPos(hero, foe);
		friend.pos = friendAt;
		int free = new StoneOfBlink().throwPos(hero, foe);
		Ballistica push = new Ballistica(row, foe, Ballistica.MAGIC_BOLT);
		WandOfBlastWave.throwChar(hero, push, 2, false, false, this);
		r.check("no hero leaps or is knocked onto another player", blink == row + 4 && free == foe && push.collisionPos == friendAt, blink - row + " " + (free - row) + " " + (push.collisionPos - row));

		rat.pos = row + 3;
		Rat second = rat(foe);
		int stopped = new Item().throwPos(hero, foe);
		r.check("another enemy in the way still stops the shot", stopped == row + 3, "" + (stopped - row));
		Actor.remove(second);
	}

	private Hero friend(int cell) {
		Hero shooter = hero, h = new Hero();
		Dungeon.hero = h;
		h.live();
		HeroClass.MAGE.initHero(h);
		h.pos = cell;
		h.HP = h.HT = 100_000;
		Dungeon.hero = shooter;
		Actor.add(h);
		Stage.dress(level, List.of(shooter, h));
		return h;
	}

	// ---- the stage

	/** Opens a floor with no monsters and puts the hero at the left of six plain cells in a line. */
	private int open(int depth) {
		hero = floors.open(depth);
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

	/** A rat already after the hero. */
	private Rat rat(int cell) {
		Rat rat = new Rat();
		rat.HP = rat.HT = 10_000;
		rat.pos = cell;
		level.mobs.add(rat);
		Stage.dress(rat);
		Actor.add(rat);
		rat.aggro(hero);
		rat.state = rat.HUNTING;
		return rat;
	}

	private static void run(float seconds) {
		for (int i = 0, n = Math.round(seconds / RealTime.DT); i < n; i++) RealTime.tick();
	}
}
