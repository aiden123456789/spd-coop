package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.ItemStatusHandler;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLevitation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfMindVision;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfArcaneArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfDragonsBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfIcyTouch;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfToxicEssence;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfEarthenArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfMagicalSight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfStamina;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Javelin;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Signal;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;
import spdcoop.api.AttackMode;
import spdcoop.api.Junk;
import spdcoop.realtime.Combat;
import spdcoop.realtime.Heal;
import spdcoop.realtime.Marks;
import spdcoop.realtime.QuickKeys;
import spdcoop.realtime.Ranged;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.Settings;
import spdcoop.realtime.Sips;
import spdcoop.realtime.Stairs;
import spdcoop.realtime.mixin.WaterskinAccess;
import spdcoop.server.Carried;
import spdcoop.server.Saves;
import spdcoop.server.headless.Stage;

/** The quality-of-life changes, played in real time with one hero. */
final class QolCheck {
	interface Report { void check(String name, boolean ok, String detail); }
	/** A fresh floor with one hero on it. */
	interface Floors { Hero open(int depth); }

	private final Report r;
	private final Floors floors;
	private Hero hero;
	private Level level;

	private QolCheck(Report r, Floors floors) {
		this.r = r;
		this.floors = floors;
	}

	static void run(Report r, Floors floors) {
		QolCheck c = new QolCheck(r, floors);
		Settings.attackMode(AttackMode.AUTO);
		c.start();
		c.pickingUp();
		c.fighting();
		c.sneaking();
		c.hunger();
		c.searching();
		c.healing();
		c.quickHeal();
		c.shielding();
		c.charmed();
		c.sips();
		c.ranged();
		c.order();
		c.dressed();
		c.stairs();
		c.pastStairs();
		RealTime.start(false);
	}

	private void start() {
		int open = 0;
		for (HeroClass k : HeroClass.values()) if (k.isUnlocked()) open++;
		r.check("every hero can be picked from the start", open == HeroClass.values().length, open + "/" + HeroClass.values().length);
		int hidden = 0, shut = 0, tried = 0;
		for (int i = 0; i < 60; i++) {
			Dungeon.seed = 880 + i;
			Dungeon.init();
			for (int depth = 1; depth <= 2; depth++) {
				Dungeon.depth = depth;
				Dungeon.branch = 0;
				RegularLevel l = (RegularLevel) Dungeon.newLevel();
				Room first = l.room(l.entrance());
				if (first == null) continue;
				boolean way = false;
				for (Room.Door d : first.connected.values()) {
					int t = l.map[l.pointToCell(new Point(d.x, d.y))];
					if (t != Terrain.SECRET_DOOR) way = true;
					else if (depth == 1) hidden++;
				}
				tried++;
				if (!way) shut++;
			}
		}
		r.check("the first room's doors are there from the start", !SPDSettings.intro() && tried > 100 && hidden == 0 && shut == 0,
				tried + " floors, " + hidden + " doors hidden on floor 1, " + shut + " first rooms with no way out in sight");
	}

	private void pickingUp() {
		int row = open(3);
		Item potion = new PotionOfHealing(), sword = new Sword();
		level.drop(potion, row + 1);
		level.drop(new Gold(50), row + 2);
		level.drop(sword, row + 2);
		int gold = Dungeon.gold;
		float time = walk(row + 3);
		boolean all = has(PotionOfHealing.class) && has(Sword.class) && Dungeon.gold == gold + 50
				&& level.heaps.get(row + 1) == null && level.heaps.get(row + 2) == null;
		r.check("walking over items picks them all up without stopping", all && time < 0.65f, String.format("3 tiles in %.2f s", time));

		level.drop(new Food(), row + 2);
		float click = walk(row + 2);
		r.check("clicking an item picks it up at once too", level.heaps.get(row + 2) == null && click < 0.3f, String.format("%.2f s", click));

		while (new Sword().collect(hero.belongings.backpack)) { }
		level.drop(new Dagger(), row + 1);
		level.drop(new Gold(5), row + 1);
		walk(row);
		Heap left = level.heaps.get(row + 1);
		r.check("a full bag leaves the item there, and still takes gold", left != null && left.size() == 1 && left.peek() instanceof Dagger && Dungeon.gold == gold + 55, "");

		Bomb bomb = new Bomb();
		Heap lit = level.drop(bomb, row + 2);
		bomb.fuse = new Bomb.Fuse().ignite(bomb);
		level.drop(new Food(), row + 3).type = Heap.Type.CHEST;
		hero.pos = row + 1;
		if (hero.handle(row + 2)) hero.curAction = new com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction.Move(row + 3);
		hero.next();
		run(0.6f);
		r.check("a lit bomb and a chest are left alone", hero.pos == row + 3 && bomb.fuse != null && level.heaps.get(row + 3) != null && lit.items.contains(bomb), "");
	}

	private void fighting() {
		int row = open(1);
		hero.belongings.weapon = new Dagger();
		hero.belongings.weapon.identify();
		Rat left = rat(row - 1), right = rat(row + 1);
		run(5);
		int before = Stage.attacks(hero);
		r.check("nobody is hit until the player strikes first", before == 0, before + " swings");
		click(right.pos);
		run(8);
		int hits = Stage.attacks(hero);
		r.check("then only that enemy, again and again", hits >= 7 && right.HP < right.HT && left.HP == left.HT, hits + " swings, the other rat untouched " + (left.HP == left.HT));
		click(left.pos);
		run(4);
		int rightHp = right.HP;
		run(4);
		r.check("clicking the other one switches to it", left.HP < left.HT && right.HP == rightHp, "");
		right.HP = 0;
		int w = level.width();
		hero.handle(row + w);
		hero.next();
		run(2.5f); // the last swing, then the step
		boolean moved = hero.pos == row + w;
		int then = Stage.attacks(hero);
		run(5);
		r.check("moving away ends the fight, even with it next to you", moved && level.adjacent(left.pos, hero.pos) && Stage.attacks(hero) == then, (Stage.attacks(hero) - then) + " swings after");
		left.HP = 1;
		Rat other = rat(row + w + 1);
		run(0.5f); // a new enemy coming into view interrupts the hero, as in the original
		click(left.pos);
		run(6);
		r.check("killing one enemy doesn't start on the next", !left.isAlive() && other.HP == other.HT, "left alive " + left.isAlive());
	}

	private void sneaking() {
		int tried = 0, lasts = 0, landed = 0, once = 0, lost = 0;
		for (int depth = 1; depth <= 4; depth++) {
			for (int again = 0; again < 2; again++) {
				open(depth);
				int[] d = doorway();
				if (d == null) continue;
				tried++;
				hero.belongings.weapon = new Dagger();
				hero.pos = d[2];
				Rat rat = rat(d[0]);
				rat.state = rat.WANDERING;
				rat.beckon(hero.pos);
				for (int i = 0; i < 200 && rat.pos != d[1]; i++) RealTime.tick();
				run(5);
				boolean noticed = rat.state == rat.HUNTING && Stage.attacks(rat) > 0;
				if (noticed && rat.pos == d[1] && rat.surprisedBy(hero)) lasts++;
				if (again == 1) {
					// Step back and return: the chance is gone.
					hero.pos = d[2] + (d[2] - d[1]);
					run(0.1f);
					hero.pos = d[2];
					run(0.1f);
					if (!rat.surprisedBy(hero)) lost++;
					continue;
				}
				int sneaks = Statistics.sneakAttacks;
				click(rat.pos);
				run(0.8f); // it comes on the next beat
				if (Statistics.sneakAttacks == sneaks + 1 && rat.HP < rat.HT) landed++;
				run(5);
				if (Statistics.sneakAttacks == sneaks + 1) once++;
			}
		}
		r.check("5 s after an enemy steps through the door it can still be sneak attacked", tried >= 6 && lasts == tried, lasts + "/" + tried);
		r.check("the sneak attack lands, once", landed == once && landed * 2 == tried, landed + " landed, " + once + " only once, of " + tried / 2);
		r.check("moving gives the chance up", lost * 2 == tried, lost + "/" + tried / 2);
	}

	/** With an enemy next to them, a step on the stairs is enough, down or up. The way out, and down with the Amulet, wait for a click. */
	private void stairs() {
		int tried = 0, down = 0, up = 0, out = 0, amulet = 0, wide = 0;
		StringBuilder off = new StringBuilder();
		BiPredicate<Hero, LevelTransition> real = Stairs.take;
		LevelTransition[] taken = {null};
		int[] where = {-1};
		Stairs.take = (h, t) -> {
			taken[0] = t;
			where[0] = h.pos;
			return true;
		};
		try {
			for (int depth : new int[] {1, 2, 3, 4, 6, 7, 11, 12, 16, 17, 21, 22}) {
				for (int way = 0; way < 4; way++) {
					load(depth);
					RealTime.start(true);
					LevelTransition t = level.getTransition(way % 2 == 1 ? LevelTransition.Type.REGULAR_ENTRANCE : LevelTransition.Type.REGULAR_EXIT);
					if (way % 2 == 1 && t == null) t = level.getTransition(LevelTransition.Type.SURFACE);
					int[] near = PathFinder.NEIGHBOURS8;
					int from = -1, beside = -1;
					for (int o : near) {
						int c = t.cell() + o;
						if (!level.passable[c] || level.avoid[c] || level.traps.get(c) != null || level.getTransition(c) != null) continue;
						if (from < 0) from = c;
						else if (beside < 0 && level.adjacent(from, c)) beside = c;
					}
					if (from < 0) continue;
					if (beside < 0) for (int o : near) if (level.passable[from + o] && from + o != t.cell() && level.traps.get(from + o) == null) beside = from + o;
					if (beside < 0) continue;
					if (way == 0) tried++;
					if (way == 3) t.set(t.left - 1, t.top - 1, t.right + 1, t.bottom + 1); // it begins on them
					hero.pos = from;
					Dungeon.observe();
					Rat rat = rat(beside);
					rat.HP = rat.HT = 10_000;
					rat.aggro(hero);
					rat.state = rat.HUNTING;
					run(2);
					taken[0] = null;
					Statistics.amuletObtained = way == 2;
					click(t.cell());
					for (int i = 0; i < 80 && hero.pos == from; i++) RealTime.tick();
					boolean there = hero.pos == t.cell(), seen = !hero.getVisibleEnemies().isEmpty();
					if (way == 0 && taken[0] == t && where[0] == t.cell() && seen) down++;
					else if (way == 1 && t.type == LevelTransition.Type.SURFACE && taken[0] == null) out++;
					else if (way == 1 && t.type != LevelTransition.Type.SURFACE && taken[0] == t && seen) up++;
					else if (way == 3 && taken[0] == null && there) wide++;
					else if (way == 2 && taken[0] == null) amulet++;
					else off.append(String.format(" %d/%d there %s seen %s", depth, way, there, seen));
				}
			}
		} finally {
			Stairs.take = real;
			Statistics.amuletObtained = false;
		}
		r.check("a step on the stairs down takes the hero down, enemies or not", tried >= 8 && down == tried, down + "/" + tried + off);
		r.check("so does one on the stairs up, but not on the way out, nor down with the Amulet, nor from one of their cells to the next", up >= 8 && out == 1 && amulet >= 8 && wide >= 8 && off.length() == 0,
				up + ", " + out + ", " + amulet + ", " + wide + off);
	}

	/** A walk to somewhere else goes around the stairs, and over them without taking them if there is no other way. */
	private void pastStairs() {
		int tried = 0, around = 0, arrived = 0, over = 0, blocked = 0;
		StringBuilder off = new StringBuilder();
		BiPredicate<Hero, LevelTransition> real = Stairs.take;
		int[] taken = {0};
		Stairs.take = (h, t) -> {
			taken[0]++;
			return true;
		};
		try {
			for (int depth : new int[] {1, 2, 3, 4, 6, 7, 8, 9, 11, 12, 13, 16, 17, 18, 21, 22, 23}) {
				for (int way = 0; way < 3; way++) {
					load(depth);
					RealTime.start(true);
					LevelTransition t = level.getTransition(way != 1 ? LevelTransition.Type.REGULAR_EXIT : LevelTransition.Type.REGULAR_ENTRANCE);
					if (t == null) continue;
					// Two cells with the stairs between them, on the shortest way.
					int from = -1, to = -1;
					for (int o : PathFinder.NEIGHBOURS8) {
						int a = t.cell() + o, b = t.cell() - o;
						if (from < 0 && level.passable[a] && level.passable[b] && !level.pit[a] && !level.pit[b] && level.heaps.get(b) == null && level.plants.get(b) == null) {
							from = a;
							to = b;
						}
					}
					if (from < 0) continue;
					for (int c = 0; c < level.length(); c++) level.visited[c] = true;
					tried++;
					taken[0] = 0;
					hero.pos = from;
					Dungeon.observe();
					if (way == 2) for (int c = 0; c < level.length(); c++) level.passable[c] &= c == from || c == to || t.inside(c); // a corridor
					boolean[] free = Stairs.around(hero, to, level.passable);
					boolean another = PathFinder.find(from, to, free) != null;
					if (!another) blocked++;
					boolean on = false;
					click(to);
					for (int i = 0; i < 1200 && hero.pos != to; i++) {
						RealTime.tick();
						if (hero.curAction == null && hero.ready && hero.pos != to) click(to);
						on |= t.inside(hero.pos);
					}
					if (hero.pos == to && taken[0] == 0) arrived++;
					else off.append(String.format(" %d/%d at %d of %d, taken %d", depth, way, hero.pos, to, taken[0]));
					if (another && !on) around++;
					if (!another && on) over++;
				}
			}
		} finally {
			Stairs.take = real;
		}
		r.check("a walk to somewhere else never takes the stairs on the way", tried >= 4 && arrived == tried, arrived + "/" + tried + off);
		r.check("it goes around them, and over them only if there is no other way", blocked > 0 && around == tried - blocked && over == blocked, around + " around, " + over + " over, " + blocked + " without another way");
	}

	private void hunger() {
		int row = open(2);
		run(60);
		int idle = level();
		hero.rest(false);
		run(3);
		hero.rest(true);
		run(20);
		int rested = level();
		hero.resting = false;
		run(1);
		r.check("standing still or resting never makes the hero hungrier", idle == 0 && rested == 0, idle + " after a minute, " + rested + " after resting");
		int steps = 0;
		for (int i = 0; i < 20; i++) {
			walk(row + (i % 2 == 0 ? 3 : 0));
			steps += 3;
		}
		run(4);
		int walked = level();
		r.check("a step is a turn of hunger", Math.abs(walked - steps) <= 1, walked + " after " + steps + " steps");
		Rat rat = rat(row + 1);
		run(0.5f);
		click(rat.pos);
		int s = 0;
		run(10);
		int swings = Stage.attacks(hero) - s;
		run(0);
		r.check("so is a swing", swings >= 7 && Math.abs(level() - walked - swings) <= 1, (level() - walked) + " for " + swings + " swings");
	}

	private void searching() {
		int row = open(2);
		run(1);
		hero.search(true);
		int ticks = 0;
		while (!hero.ready && ticks < 100) { RealTime.tick(); ticks++; }
		float time = walk(row + 1);
		r.check("the hero can walk right after a search", ticks <= 2 && hero.pos == row + 1 && time < 0.3f, ticks + " steps of the clock");
		run(2);
		r.check("a search costs as much food as before", Math.abs(level() - 7) <= 1, level() + ", expected 6 and a step");
	}

	/** One button for whatever heals best, which must not waste anything or give anything away. */
	private void healing() {
		open(2);
		hero.HT = hero.HP = 100;
		PotionOfHealing potion = new PotionOfHealing();
		potion.collect(hero.belongings.backpack);
		forget(potion); // a warrior knows it from the start
		hero.HP = 20;
		boolean secret = !potion.isKnown() && Heal.use(hero) == null && has(PotionOfHealing.class);
		potion.identify();
		hero.HP = 90;
		boolean kept = Heal.use(hero) == null && has(PotionOfHealing.class);
		Waterskin water = hero.belongings.getItem(Waterskin.class);
		if (water == null) (water = new Waterskin()).collect(hero.belongings.backpack);
		((WaterskinAccess) water).spdcoop$volume(10);
		boolean sip = Heal.use(hero) == water && hero.HP == 100 && ((WaterskinAccess) water).spdcoop$volume() == 8;
		run(2);
		hero.HP = 60;
		boolean enough = Heal.use(hero) == water; // eight drops are the 40 that is missing
		run(2);
		((WaterskinAccess) water).spdcoop$volume(4);
		hero.HP = 20;
		boolean drunk = Heal.use(hero) == potion && !has(PotionOfHealing.class);
		run(3);
		boolean healed = hero.HP > 20;
		r.check("healing leaves an unknown potion alone", secret, "");
		r.check("healing does not spend a potion on a scratch", kept, "");
		r.check("healing drinks only the water it needs", sip && enough, sip + " " + enough);
		r.check("healing takes the potion when water is not enough", drunk && healed, drunk + ", " + hero.HP + " health");
		new PotionOfHealing().collect(hero.belongings.backpack);
		((WaterskinAccess) water).spdcoop$volume(0);
		hero.HP = 20;
		r.check("a second potion waits while the first still works", Heal.use(hero) == null && has(PotionOfHealing.class), "");
		hero.buff(Healing.class).detach();
		hero.rest(false);
		boolean busy = !hero.ready;
		Heal.press();
		boolean waits = has(PotionOfHealing.class) && QuickKeys.waiting();
		for (int i = 0; i < 200 && QuickKeys.waiting(); i++) {
			RealTime.tick();
			QuickKeys.frame(RealTime.DT, n -> Heal.press());
		}
		r.check("pressed while busy, healing comes right after", busy && waits && !has(PotionOfHealing.class), busy + " " + waits);
	}

	/** What the player picked goes before what the button would take, and the wheel's choice is taken as it is. */
	private void quickHeal() {
		open(2);
		hero.HT = hero.HP = 100;
		PotionOfHealing potion = new PotionOfHealing();
		potion.identify().collect(hero.belongings.backpack);
		Waterskin water = hero.belongings.getItem(Waterskin.class);
		if (water == null) (water = new Waterskin()).collect(hero.belongings.backpack);
		((WaterskinAccess) water).spdcoop$volume(12);
		String before = Settings.quickHeal();
		Heal.choose(null);
		hero.HP = 50;
		boolean usual = Heal.next(hero) == water;
		Heal.choose(potion);
		boolean picked = Heal.next(hero) == potion && Heal.known(hero).size() == 2;
		hero.HP = 95;
		boolean kept = Heal.use(hero) == null && has(PotionOfHealing.class);
		hero.HP = 50;
		boolean used = Heal.use(hero) == potion;
		run(3);
		boolean falls = Heal.next(hero) == water;
		hero.HP = 99;
		Heal.take(water);
		boolean taken = ((WaterskinAccess) water).spdcoop$volume() == 11;
		Settings.quickHeal(before);
		r.check("the healing button takes what the player has chosen", usual && picked && kept && used, usual + " " + picked + " " + kept + " " + used);
		r.check("and something else when that has run out", falls && taken, falls + " " + taken);
	}

	/** A potion of shielding is the last choice but for water, which is weighed as ever. */
	private void shielding() {
		open(2);
		hero.HT = hero.HP = 100;
		String before = Settings.quickHeal();
		Heal.choose(null);
		Waterskin water = hero.belongings.getItem(Waterskin.class);
		if (water == null) (water = new Waterskin()).collect(hero.belongings.backpack);
		((WaterskinAccess) water).spdcoop$volume(0);
		PotionOfShielding shield = new PotionOfShielding();
		PotionOfHealing potion = new PotionOfHealing();
		shield.collect(hero.belongings.backpack);
		potion.collect(hero.belongings.backpack);
		forget(potion); // the game knows both or neither: one is the exotic kind of the other
		boolean secret = !Heal.known(hero).contains(shield);
		potion.identify();
		boolean offered = Heal.known(hero).contains(shield);
		boolean first = true;
		for (int hp : new int[] {100, 95, 60, 50, 20, 1}) {
			hero.HP = hp;
			first &= Heal.next(hero) == potion;
		}
		((WaterskinAccess) water).spdcoop$volume(4);
		hero.HP = 85;
		boolean sip = Heal.next(hero) == water;
		hero.HP = 20;
		boolean drunk = Heal.use(hero) == potion;
		run(3);
		((WaterskinAccess) water).spdcoop$volume(0);
		hero.HP = 20;
		boolean waits = Heal.use(hero) == null && has(PotionOfShielding.class);
		hero.buff(Healing.class).detach();
		((WaterskinAccess) water).spdcoop$volume(4);
		hero.HP = 85;
		boolean stillSip = Heal.next(hero) == water;
		hero.HP = 90;
		((WaterskinAccess) water).spdcoop$volume(0);
		boolean kept = Heal.use(hero) == null && has(PotionOfShielding.class);
		hero.HP = 20;
		boolean last = Heal.next(hero) == shield && Heal.use(hero) == shield;
		run(3);
		Barrier b = hero.buff(Barrier.class);
		boolean works = b != null && b.shielding() > 50 && !has(PotionOfShielding.class);
		new PotionOfShielding().collect(hero.belongings.backpack);
		boolean once = Heal.use(hero) == null && has(PotionOfShielding.class);
		Settings.quickHeal(before);
		r.check("a potion of shielding is offered once it is known, and comes after everything that heals", secret && offered && first && drunk && last && works,
				secret + " " + offered + " " + first + " " + drunk + " " + last + " " + works);
		r.check("water is taken as before, and no shield is wasted", sip && stillSip && waits && kept && once, sip + " " + stillSip + " " + waits + " " + kept + " " + once);
	}

	/** A hero who is charmed waits it out, and is told so once and not 40 times a second. */
	private void charmed() {
		open(2);
		hero.HT = hero.HP = 5000;
		AttackMode before = Settings.attackMode();
		int[] told = {0};
		String line = Messages.get(Charm.class, "cant_attack");
		Signal.Listener<String> ear = text -> {
			if (text.contains(line)) told[0]++;
			return false;
		};
		GLog.update.add(ear);
		try {
			List<Integer> free = new java.util.ArrayList<>();
			for (int n : PathFinder.NEIGHBOURS8) if (level.passable[hero.pos + n] && Actor.findChar(hero.pos + n) == null) free.add(hero.pos + n);
			Rat charmer = rat(free.get(0)), other = rat(free.get(1));
			charmer.state = charmer.PASSIVE;
			other.state = other.PASSIVE;
			Settings.attackMode(AttackMode.AUTO);
			run(1); // to look around
			click(charmer.pos);
			run(6);
			boolean fights = charmer.HP < charmer.HT;
			Buff.affect(hero, Charm.class, 8f).object = charmer.id();
			int hp = charmer.HP;
			run(4);
			boolean waits = charmer.HP == hp && told[0] == 0 && hero.buff(Charm.class) != null;
			for (int i = 0; i < 20; i++) {
				click(charmer.pos);
				RealTime.tick(); // which is when the hero acts on it
			}
			boolean once = told[0] == 1 && charmer.HP == hp;
			run(12);
			boolean goesOn = hero.buff(Charm.class) == null && charmer.HP < hp && told[0] == 1;
			r.check("a charmed hero waits in silence, says why when asked, and fights on afterwards", fights && waits && once && goesOn,
					fights + " " + waits + " " + once + " " + goesOn + ", told " + told[0]);
			Settings.attackMode(AttackMode.MANUAL);
			told[0] = 0;
			other.state = other.HUNTING; // the key passes over who is not in the fight
			Buff.affect(hero, Charm.class, 500f).object = charmer.id(); // every bite takes 5 turns off
			hp = charmer.HP;
			int its = other.HP;
			Combat.held = true;
			run(6);
			Combat.held = false;
			r.check("with the attack key held, a charmed hero hits somebody else", charmer.HP == hp && other.HP < its && told[0] == 0, charmer.HP - hp + " " + (other.HP - its) + ", told " + told[0]);
		} finally {
			Combat.held = false;
			GLog.update.remove(ear);
			Settings.attackMode(before);
		}
	}

	private List<String> said;

	/** Two bottles of a kind, and the first one drunk. */
	private void two(Potion p) {
		open(2);
		hero.HT = 200;
		hero.HP = 60;
		hero.belongings.backpack.items.clear();
		p.identify().quantity(2).collect(hero.belongings.backpack);
		said.clear();
		sip(p);
	}

	private void sip(Potion p) {
		for (int i = 0; i < 80 && !hero.ready; i++) RealTime.tick();
		p.execute(hero, Potion.AC_DRINK);
	}

	/** Clicking a potion twice does not drink two. */
	private void sips() {
		said = new java.util.ArrayList<>();
		Signal.Listener<String> ear = text -> {
			said.add(text);
			return false;
		};
		GLog.update.add(ear);
		StringBuilder twice = new StringBuilder(), later = new StringBuilder();
		try {
			for (Potion p : new Potion[] {new PotionOfInvisibility(), new PotionOfPurity(), new PotionOfHaste(), new PotionOfLevitation(), new PotionOfMindVision(),
					new PotionOfMagicalSight(), new PotionOfStamina(), new PotionOfCleansing(), new ElixirOfDragonsBlood(), new ElixirOfIcyTouch(), new ElixirOfToxicEssence(),
					new ElixirOfFeatherFall(), new ElixirOfArcaneArmor(), new ElixirOfAquaticRejuvenation(), new PotionOfEarthenArmor(), new PotionOfHealing(),
					new ElixirOfHoneyedHealing(), new PotionOfShielding()}) {
				two(p);
				String name = p.getClass().getSimpleName();
				boolean first = p.quantity() == 1;
				sip(p);
				boolean told = said.stream().anyMatch(t -> t.contains("You just used a") && t.contains(p.name()));
				if (!first || p.quantity() != 1 || !told) twice.append(name).append(' ').append(p.quantity()).append(said).append("; ");
				if (p instanceof ElixirOfArcaneArmor || p instanceof ElixirOfAquaticRejuvenation || p instanceof PotionOfEarthenArmor) continue; // these take minutes
				float start = RealTime.world();
				while (Sips.refusal(hero, p) != null && RealTime.world() - start < 120) {
					hero.HP = Math.min(hero.HP, 60);
					RealTime.tick();
				}
				float took = RealTime.world() - start;
				sip(p);
				if (hero.belongings.backpack.contains(p) || took > 115) later.append(name).append(' ').append(took).append("; ");
				if (p instanceof PotionOfInvisibility) r.check("invisibility can be drunk again when half of it is over", took > 7 && took < 12, took + " s");
			}
			r.check("a second click drinks no second potion, and says why", twice.length() == 0, twice.toString());
			r.check("and later there is another", later.length() == 0, later.toString());

			PotionOfShielding shield = new PotionOfShielding();
			two(shield);
			hero.buff(Barrier.class).detach();
			hero.HP = hero.HT;
			shield.quantity(2);
			boolean button = Heal.use(hero) == null && shield.quantity() == 2;
			sip(shield);
			boolean full = shield.quantity() == 1 && hero.buff(Barrier.class) != null && hero.HP == hero.HT;
			sip(shield);
			boolean once = shield.quantity() == 1 && said.stream().anyMatch(t -> t.contains("You just used a") && t.contains(shield.name()));
			r.check("a shield can be put up at full health, but not twice, and not by the healing button", full && once && button, full + " " + once + " " + button + " " + said);
			said.clear();
			PotionOfHealing heal = new PotionOfHealing();
			two(heal);
			hero.buff(Healing.class).detach();
			hero.HP = hero.HT;
			sip(heal);
			boolean fullToo = heal.quantity() == 1 && said.contains(GLog.WARNING + "You are at full health.");
			Buff.affect(hero, Poison.class).set(5);
			sip(heal);
			boolean cures = hero.buff(Poison.class) == null;
			r.check("nobody drinks healing at full health, but for a cure", fullToo && cures, "" + fullToo + " " + cures + " " + said);

			PotionOfInvisibility unknown = new PotionOfInvisibility();
			two(unknown);
			forget(unknown);
			boolean secret = Sips.refusal(hero, unknown) == null;
			unknown.identify();
			PotionOfShielding small = new PotionOfShielding();
			two(small);
			hero.buff(Barrier.class).detach();
			Buff.affect(hero, Barrier.class).setShield(50); // from something else
			boolean other = Sips.refusal(hero, small) == null;
			r.check("an unknown potion is not given away, and other shields do not count", secret && other, secret + " " + other);
		} finally {
			GLog.update.remove(ear);
		}
	}

	/** What the ranged button offers and takes, quickslot or not, and what comes next when that has run out. */
	private void ranged() {
		open(2);
		hero.belongings.weapon = null;
		hero.belongings.backpack.items.clear();
		String before = Settings.ranged();
		Ranged.newGame();
		Settings.ranged("");
		boolean nothing = Ranged.known(hero).isEmpty() && Ranged.next(hero) == null;
		PotionOfFrost frost = new PotionOfFrost();
		PotionOfHealing healing = new PotionOfHealing();
		Wand wand = new WandOfMagicMissile();
		Item knife = new ThrowingKnife(), javelin = new Javelin(), bomb = new Bomb(), bow = new SpiritBow();
		for (Item i : new Item[] {frost, healing, wand, knife, javelin, bomb, bow, new Sword()}) i.collect(hero.belongings.backpack);
		forget(frost);
		boolean secret = !Ranged.known(hero).contains(frost);
		frost.identify();
		healing.identify();
		List<Item> all = Ranged.known(hero);
		boolean offered = all.size() == 6 && all.containsAll(List.of(frost, wand, knife, javelin, bomb, bow)) && all.get(0) == bow && all.get(5) == frost;
		r.check("the ranged button offers all that is thrown or shot", nothing && offered, nothing + " " + all);
		r.check("and no potion the player does not know", secret, "");

		boolean usual = Ranged.next(hero) == bow;
		Ranged.choose(javelin);
		boolean chosen = Ranged.next(hero) == javelin;
		javelin.detachAll(hero.belongings.backpack);
		boolean weapon = Ranged.next(hero) == knife;
		knife.detachAll(hero.belongings.backpack);
		boolean last = Ranged.next(hero) == bow;
		bow.detachAll(hero.belongings.backpack);
		boolean spared = Ranged.next(hero) == null;
		javelin.collect(hero.belongings.backpack);
		boolean back = Ranged.next(hero) == javelin;
		r.check("a ranged item that runs out gives way to another weapon, not to a wand, bomb or potion", usual && chosen && weapon && last && spared && back,
				usual + " " + chosen + " " + weapon + " " + last + " " + spared + " " + back);

		javelin.detachAll(hero.belongings.backpack);
		Ranged.newGame();
		boolean fresh = Ranged.next(hero) == wand;
		wand.curCharges = 0;
		wand.curChargeKnown = false;
		boolean unsure = !Ranged.empty(wand);
		wand.curChargeKnown = true;
		r.check("in a new game an old choice does not count, and an empty wand is only empty once that is known", fresh && unsure && Ranged.empty(wand), fresh + " " + unsure);
		Settings.ranged(before);
	}

	/** By kind, the better ones first, junk behind everything. */
	private void order() {
		open(2);
		hero.belongings.backpack.items.clear();
		Item potion = new PotionOfHealing(), dagger = new Dagger(), sword = new Sword(), food = new Food(), second = new Sword();
		second.level(2);
		for (Item i : new Item[] {potion, dagger, food, sword, second}) i.identify().collect(hero.belongings.backpack);
		List<Item> all = hero.belongings.backpack.items;
		boolean sorted = all.equals(List.of(second, sword, dagger, food, potion));
		String was = all.toString();
		boolean offered = sword.actions(hero).contains(Marks.ACTION);
		sword.execute(hero, Marks.ACTION);
		boolean last = all.equals(List.of(second, dagger, food, potion, sword)) && Marks.junk(hero).equals(List.of(sword));
		new Gold(1).doPickUp(hero);
		com.watabou.utils.Bundle b = new com.watabou.utils.Bundle();
		b.put("it", sword);
		boolean saved = Junk.is(b.get("it"));
		level.drop(sword.detachAll(hero.belongings.backpack), hero.pos + 1);
		r.check("the bag is sorted by kind with junk last", sorted && offered && last && saved, was + " " + offered + " " + last + " " + saved);
		r.check("junk that is dropped is not junk for whoever finds it", !Junk.is(sword), "");
	}

	/** A friend's hero in another window has their armour on again once they have their things back. */
	private void dressed() {
		open(2);
		LeatherArmor armor = new LeatherArmor();
		hero.belongings.armor = armor;
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(hero, LostInventory.class);
		armor.keptThoughLostInvent = true;
		byte[] without = Saves.whole(hero);
		hero.buff(LostInventory.class).detach();
		armor.keptThoughLostInvent = false;
		byte[] with = Saves.whole(hero);
		int before = -1, after = -1;
		try {
			Hero friend = (Hero) Saves.readActor(without);
			before = friend.tier();
			Carried.merge(friend, with);
			after = friend.tier();
		} catch (java.io.IOException e) {
			throw new IllegalStateException(e);
		}
		r.check("a friend who has their things back is dressed", before == hero.tier() && after == hero.tier() && after > 0, before + ", then " + after + " of " + hero.tier());
	}

	private static void forget(Potion p) {
		try {
			Field handler = Potion.class.getDeclaredField("handler"), known = ItemStatusHandler.class.getDeclaredField("known");
			handler.setAccessible(true);
			known.setAccessible(true);
			((Set<?>) known.get(handler.get(null))).remove(p.getClass());
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	// ---- the stage

	private int level() { return hero.buff(Hunger.class).hunger(); }

	private boolean has(Class<? extends Item> k) { return hero.belongings.getItem(k) != null; }

	/** Opens a floor with no monsters and puts the hero at the left of four plain cells with room around them. */
	private void load(int depth) {
		hero = floors.open(depth);
		hero.HP = hero.HT = 100_000;
		level = Dungeon.level;
		for (Mob m : new ArrayList<>(level.mobs)) Actor.remove(m);
		level.mobs.clear();
	}

	private int open(int depth) {
		load(depth);
		int row = -1;
		for (int c = 0; c < level.length() && row < 0; c++) {
			boolean ok = true;
			for (int x = -1; x <= 3 && ok; x++) for (int y = -1; y <= 1 && ok; y++) ok = plain(c + x + y * level.width());
			if (ok) row = c;
		}
		if (row < 0) throw new IllegalStateException("no open floor");
		hero.pos = row;
		RealTime.start(true);
		run(0.3f);
		return row;
	}

	private boolean plain(int c) {
		return c > 0 && c < level.length() && level.insideMap(c) && level.passable[c] && !level.avoid[c] && !level.pit[c]
				&& level.map[c] != Terrain.DOOR && level.map[c] != Terrain.HIGH_GRASS && level.heaps.get(c) == null
				&& level.plants.get(c) == null && level.traps.get(c) == null && level.getTransition(c) == null;
	}

	/** A closed door with floor on both sides in a line: far side, door, near side with a cell behind it. */
	private int[] doorway() {
		for (int c = 0; c < level.length(); c++) {
			if (level.map[c] != Terrain.DOOR || level.heaps.get(c) != null) continue;
			for (int o : PathFinder.NEIGHBOURS4) {
				if (plain(c + o) && plain(c - o) && plain(c - 2 * o) && plain(c + 2 * o)) return new int[] {c + 2 * o, c, c - o};
			}
		}
		return null;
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
		for (int i = 0; i < 40 && !hero.ready; i++) RealTime.tick();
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
