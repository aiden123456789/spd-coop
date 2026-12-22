package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Rankings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.shatteredpixel.shatteredpixeldungeon.ui.TargetHealthIndicator;
import com.watabou.utils.PathFinder;
import java.util.ArrayList;
import java.util.List;
import spdcoop.revive.Fallen;
import spdcoop.revive.Revive;

/** Being downed and helped up, with two heroes on one floor. */
final class ReviveCheck {
	interface Report { void check(String name, boolean ok, String detail); }
	/** A fresh floor with two heroes on it. */
	interface Floors { List<Hero> open(int depth); }
	/** Runs every turn due by this time. */
	interface Clock { void step(float clock, List<Hero> heroes); }

	private final Report r;
	private final Floors floors;
	private final Clock clock;
	private List<Hero> heroes;
	private Hero up, down;

	private ReviveCheck(Report r, Floors floors, Clock clock) {
		this.r = r;
		this.floors = floors;
		this.clock = clock;
	}

	static void run(Report r, Floors floors, Clock clock) {
		ReviveCheck c = new ReviveCheck(r, floors, clock);
		c.basics();
		c.rooms();
		c.bosses();
		c.tengu();
		c.ankh();
		c.pit();
		c.fire();
		c.again();
		c.nobodyLeft();
	}

	private void basics() {
		open(2);
		int cell = roomy();
		down.pos = cell;
		up.pos = cell - 1;
		RingOfEnergy ring = new RingOfEnergy();
		down.belongings.ring = ring;
		ring.activate(down);
		WandOfMagicMissile wand = new WandOfMagicMissile();
		wand.collect(down.belongings.backpack);
		down.buff(Hunger.class).affectHunger(-200);
		Buff.affect(down, Poison.class).set(50);
		down.HP = down.HT = 500;
		List<Item> had = new ArrayList<>();
		for (Item i : down.belongings) had.add(i);
		wait(20);
		up.HP = up.HT;
		down.pos = cell;
		float now = Actor.now();
		int hunger = down.buff(Hunger.class).hunger();
		int runs = Rankings.INSTANCE.totalNumber;
		kill();
		Dungeon.hero = down;
		Dungeon.fail("test");
		r.check("a hero with a teammate goes down and the run goes on",
				Revive.isDown(down) && !Actor.chars().contains(down) && Actor.chars().contains(up)
						&& Revive.at(cell) != null && Revive.at(cell).hero() == down
						&& now > 10 && Actor.now() == now && Rankings.INSTANCE.totalNumber == runs,
				"down " + Revive.isDown(down) + ", clock " + now + " to " + Actor.now());

		act(new HeroAction.Move(cell), 2);
		boolean on = up.pos == cell;
		act(new HeroAction.Move(cell + 1), 2);
		r.check("the body can be walked over", on && up.pos == cell + 1 && Revive.isDown(down), "ended at " + (up.pos - cell));

		wait(30);
		act(new HeroAction.PickUp(cell), 3);
		List<Item> has = new ArrayList<>();
		for (Item i : down.belongings) has.add(i);
		r.check("stepping onto the body on purpose helps them up", up.pos == cell && !Revive.isDown(down) && down.isAlive()
				&& Actor.chars().contains(down) && down.pos != up.pos && Dungeon.level.adjacent(down.pos, cell)
				&& Revive.at(cell) == null, "at " + (down.pos - cell));
		r.check("they get up with a third of their health", Math.abs(down.HP - down.HT / 3f) <= 1.5f, down.HP + "/" + down.HT);
		int then = down.buff(Hunger.class).hunger();
		r.check("poison is gone and hunger is where it was", down.buff(Poison.class) == null && Math.abs(then - hunger) <= 4, hunger + " to " + then);
		r.check("they keep every item, still working", has.equals(had) && down.buff(RingOfEnergy.Energy.class) != null && charged(wand),
				has.size() + "/" + had.size() + " items");
		int from = down.pos;
		int to = step(from);
		down.curAction = new HeroAction.Move(to);
		wait(2);
		r.check("they can act again, on the same clock as everyone", down.pos == to && Math.abs(down.cooldown()) <= 1.1f, "clock off by " + down.cooldown());
	}

	/** What stands in the way: a mob in this room, awake or not, and no other. */
	private void rooms() {
		int floorsTried = 0, sameRoom = 0, nextRoom = 0, ally = 0, cleared = 0;
		for (int depth : new int[] {1, 3, 7, 12, 17, 22}) {
			open(depth);
			int cell = roomy();
			down.pos = cell;
			up.pos = cell - 1;
			kill();
			floorsTried++;
			Mob rat = rat(cell + 1);
			rat.state = rat.SLEEPING;
			up.pos = cell; // walking there would be interrupted by the sight of the rat
			act(new HeroAction.PickUp(cell), 2);
			if (up.curAction == null && Revive.isDown(down) && up.pos == cell && "Clear the room first.".equals(Revive.blocked(cell))) sameRoom++;
			rat.pos = elsewhere(cell);
			if (Revive.blocked(cell) == null) nextRoom++;
			rat.pos = cell + 1;
			rat.alignment = Char.Alignment.ALLY;
			if (Revive.blocked(cell) == null) ally++;
			rat.alignment = Char.Alignment.ENEMY;
			rat.HP = 0;
			remove(rat);
			act(new HeroAction.PickUp(cell), 2);
			if (!Revive.isDown(down)) cleared++;
		}
		String of = "/" + floorsTried;
		r.check("a mob in the room stops it, even asleep", sameRoom == floorsTried, sameRoom + of);
		r.check("a mob in another room doesn't", nextRoom == floorsTried, nextRoom + of);
		r.check("an ally in the room doesn't", ally == floorsTried, ally + of);
		r.check("it works once the mob is dead", cleared == floorsTried, cleared + of);
	}

	private void bosses() {
		List<String> bad = new ArrayList<>();
		for (int depth : new int[] {5, 10, 15, 20, 25}) {
			open(depth);
			int cell = roomy();
			down.pos = cell;
			up.pos = cell - 1;
			kill();
			Dungeon.level.locked = true;
			act(new HeroAction.PickUp(cell), 2);
			if (!Revive.isDown(down) || !"Finish the boss fight first.".equals(Revive.blocked(cell))) bad.add(depth + " during");
			Dungeon.level.locked = false;
			clear();
			rat(cell + 2);
			if (Revive.blocked(cell) == null) bad.add(depth + " leftover mob");
			clear(); // and whatever boss the walk over there woke up
			Dungeon.level.locked = false;
			if (Revive.blocked(cell) != null) bad.add(depth + " cleared: " + Revive.blocked(cell));
			up.pos = cell;
			act(new HeroAction.PickUp(cell), 2);
			if (Revive.isDown(down)) bad.add(depth + " after: " + Revive.blocked(cell));
		}
		r.check("on all five boss floors: not during the fight, yes after", bad.isEmpty(), bad.toString());
	}

	/** Tengu's floor is rebuilt twice during the fight. The body has to come out the other end. */
	private void tengu() {
		open(10);
		PrisonBossLevel level = (PrisonBossLevel) Dungeon.level;
		if (TargetHealthIndicator.instance == null) TargetHealthIndicator.instance = new TargetHealthIndicator() {
			@Override protected void createChildren() {}
			@Override protected void layout() {}
		};
		level.progress();
		Tengu boss = null;
		for (Mob m : level.mobs) if (m instanceof Tengu t) boss = t;
		int cell = -1;
		for (int c = 0; boss != null && c < level.length() && cell < 0; c++) {
			if (level.passable[c] && level.passable[c + 1] && level.distance(c, boss.pos) == 2 && Actor.findChar(c) == null) cell = c;
		}
		boolean locked = level.locked;
		down.pos = cell;
		up.pos = cell + 1;
		kill();
		boolean during = Revive.blocked(cell) != null;
		level.progress();
		level.progress();
		level.progress();
		clear();
		int at = -1, count = 0;
		for (Heap h : level.heaps.valueList()) for (Item i : h.items) if (i instanceof Fallen) { at = h.pos; count++; }
		boolean back = false;
		if (at >= 0) {
			up.pos = at;
			act(new HeroAction.PickUp(at), 2);
			back = !Revive.isDown(down) && level.passable[down.pos];
		}
		r.check("a body in Tengu's arena is still there after the fight", locked && during && count == 1 && !level.locked && back,
				"locked " + locked + ", bodies " + count + ", back up " + back);
	}

	private void ankh() {
		open(2);
		Ankh ankh = new Ankh();
		ankh.bless();
		ankh.collect(down.belongings.backpack);
		kill();
		boolean first = down.isAlive() && !Revive.isDown(down) && Revive.at(down.pos) == null;
		kill();
		r.check("a blessed ankh goes first", first && Revive.isDown(down), "then down " + Revive.isDown(down));
	}

	private void pit() {
		open(3);
		int cell = roomy();
		down.pos = cell;
		Dungeon.level.pit[cell] = true;
		kill();
		int at = body();
		r.check("a body never drops down a hole", at >= 0 && at != cell && Dungeon.level.adjacent(at, cell), "lies at " + (at - cell));
	}

	private void fire() {
		open(2);
		int cell = roomy();
		down.pos = cell;
		up.pos = cell - 1;
		kill();
		up.pos = cell;
		int w = Dungeon.level.width();
		for (int o : new int[] {-w - 1, -w, -w + 1}) Blob.seed(cell + o, 100, ToxicGas.class, Dungeon.level);
		String why = Revive.help(up);
		r.check("they get up on the side away from fire and gas", why == null && down.pos > cell + 1, "at " + (down.pos - cell));
	}

	/** Down and up ten times each, swapping who helps, with both on one cell at the end. */
	private void again() {
		open(4);
		int cell = roomy();
		int ok = 0;
		for (int i = 0; i < 20; i++) {
			up.pos = cell - 1;
			down.pos = cell;
			kill();
			act(new HeroAction.PickUp(cell), 3);
			if (!Revive.isDown(down) && down.isAlive() && body() < 0) ok++;
			Hero h = up;
			up = down;
			down = h;
		}
		int timers = 0;
		for (Buff b : down.buffs()) if (b instanceof Hunger) timers++;
		wait(20);
		r.check("it works over and over, either way round", ok == 20 && timers == 1, ok + "/20, " + timers + " hunger");
	}

	private void nobodyLeft() {
		open(2);
		kill();
		up.HP = 0;
		r.check("the last one standing gets the usual game over", !Revive.fall(up) && !Revive.isDown(up) && Revive.isDown(down), "");
	}

	// ---- the stage

	private void open(int depth) {
		heroes = floors.open(depth);
		up = heroes.get(0);
		down = heroes.get(1);
		clear();
	}

	private void clear() {
		for (Mob m : new ArrayList<>(Dungeon.level.mobs)) remove(m);
	}

	private static void remove(Mob m) {
		Actor.remove(m);
		Dungeon.level.mobs.remove(m);
	}

	private void kill() {
		Dungeon.hero = down;
		down.HP = 0;
		down.die(this);
		Dungeon.hero = up;
	}

	private static Mob rat(int cell) {
		Rat rat = new Rat();
		rat.pos = cell;
		Dungeon.level.mobs.add(rat);
		Stage.dress(rat);
		Actor.add(rat);
		return rat;
	}

	private void act(HeroAction what, int turns) {
		up.curAction = what;
		wait(turns);
	}

	private void wait(int turns) {
		float start = Actor.now();
		for (int i = 1; i <= turns * 40; i++) clock.step(start + i / 40f, heroes);
	}

	private boolean charged(WandOfMagicMissile wand) {
		wand.curCharges = 0;
		wait(60);
		return wand.curCharges > 0;
	}

	/** A cell in an ordinary room, not one full of gas or fire, with plain floor all around and two to the right. */
	private static int roomy() {
		Level l = Dungeon.level;
		for (int c = 0; c < l.length(); c++) {
			if (!l.insideMap(c) || !plain(c) || !plain(c + 2)) continue;
			boolean ok = !(l instanceof RegularLevel rl) || rl.room(c) instanceof StandardRoom && rl.room(c) == rl.room(c - 1) && rl.room(c) == rl.room(c + 2);
			for (int o : PathFinder.NEIGHBOURS8) ok &= plain(c + o);
			if (ok) return c;
		}
		throw new IllegalStateException("no open floor");
	}

	private static boolean plain(int c) {
		Level l = Dungeon.level;
		return l.insideMap(c) && l.passable[c] && !l.avoid[c] && !l.pit[c] && l.heaps.get(c) == null
				&& l.plants.get(c) == null && l.traps.get(c) == null && l.getTransition(c) == null;
	}

	/** A cell well inside some other room. */
	private static int elsewhere(int cell) {
		RegularLevel l = (RegularLevel) Dungeon.level;
		Room here = l.room(cell);
		for (int c = 0; c < l.length(); c++) if (l.passable[c] && l.room(c) != null && l.room(c) != here) return c;
		throw new IllegalStateException("one room");
	}

	private static int step(int cell) {
		for (int o : PathFinder.NEIGHBOURS8) if (Dungeon.level.passable[cell + o] && Actor.findChar(cell + o) == null) return cell + o;
		return cell;
	}

	private static int body() {
		for (Heap h : Dungeon.level.heaps.valueList()) for (Item i : h.items) if (i instanceof Fallen) return h.pos;
		return -1;
	}
}
