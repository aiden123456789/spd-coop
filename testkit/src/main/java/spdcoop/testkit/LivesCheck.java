package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Brute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndResurrect;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import java.util.ArrayList;
import java.util.function.IntFunction;
import spdcoop.api.Difficulty;
import spdcoop.realtime.Lives;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtMob;
import spdcoop.realtime.Settings;
import spdcoop.shopkeeper.AngryShopkeeper;

/** Extra lives of a player who is alone. */
final class LivesCheck {
	private LivesCheck() {}

	/** {@code floors} opens a floor of this depth with one hero on it. */
	static void run(NetCheck.Check check, IntFunction<Hero> floors) {
		Difficulty before = Settings.difficulty();
		boolean lives = Settings.extraLives();
		int[] asked = {0};
		Runnable ask = Lives.ask;
		Lives.ask = () -> asked[0]++;
		try {
			Settings.extraLives(true);
			Settings.difficulty(Difficulty.NORMAL);
			Hero h = open(floors, 2);
			int fell = h.pos;
			Level l = Dungeon.level;
			h.damage(9000, new Gold());
			boolean lies = !h.isAlive() && asked[0] == 1 && WndResurrect.instance != null && l.heaps.get(fell) == null && h.belongings.getItem(PotionOfHealing.class) != null;
			check.check("alone a hero with extra lives who dies is asked, and the run is not over", lies, asked[0] + " " + h.HP);
			rise();
			Heap pack = l.heaps.get(fell);
			int stairs = l.getTransition(null).cell();
			check.check("an extra life brings them back at the stairs with half their health, and a backpack waits where they fell",
					h.isAlive() && h.HP == h.HT / 2 && l.distance(h.pos, stairs) <= 1 && pack != null && pack.peek() instanceof LostBackpack && h.buff(LostInventory.class) != null
							&& h.belongings.weapon() != null && h.belongings.armor() != null && h.belongings.getItem(PotionOfHealing.class) == null && Lives.used == 1 && Lives.words(2).equals("Extra lives left: 2 of 3."),
					"HP " + h.HP + " of " + h.HT + ", at " + h.pos + ", stairs " + stairs + ", pack " + pack + ", used " + Lives.used);

			Bundle b = new Bundle();
			Statistics.storeInBundle(b);
			Lives.used = 0;
			Statistics.restoreFromBundle(b);
			check.check("a saved game knows how many are used up", Lives.used == 1, "" + Lives.used);

			h.damage(9000, new Gold()); // before the backpack was found
			rise();
			int packs = 0;
			for (Heap x : l.heaps.valueList()) for (var i : x.items) if (i instanceof LostBackpack) packs++;
			h.damage(9000, new Gold());
			boolean last = Lives.offers();
			rise();
			check.check("the first backpack stays, and after three there is no other life", packs == 1 && last && Lives.used == 3 && !Lives.offers() && Lives.none() != null, packs + " " + last + " " + Lives.used);

			Settings.difficulty(Difficulty.EASY);
			h = open(floors, 2);
			h.damage(9000, new Gold());
			rise();
			check.check("on easy they leave a backpack as well, and a new run has all its lives", h.isAlive() && h.buff(LostInventory.class) != null && h.belongings.weapon() != null && h.belongings.getItem(PotionOfHealing.class) == null && Lives.used == 1, "" + Lives.used);

			h = open(floors, 2);
			Ankh ankh = new Ankh();
			ankh.bless();
			ankh.collect();
			h.damage(9000, new Gold());
			check.check("a blessed ankh goes first", h.isAlive() && Lives.used == 0 && h.belongings.getItem(Ankh.class) == null, h.HP + " " + Lives.used);

			enemies(check, floors);

			Settings.extraLives(false);
			boolean off = !Lives.offers() && Lives.none() == null;
			Settings.extraLives(true);
			open(floors, 5);
			check.check("there are none when they are off, nor on a boss floor", off && !Lives.offers() && Lives.none() != null, off + " " + Lives.none());
		} catch (Exception e) {
			e.printStackTrace();
			check.check("extra lives alone", false, e.toString());
		} finally {
			Lives.ask = ask;
			Lives.used = 0;
			WndResurrect.instance = null;
			RealTime.start(false);
			Settings.difficulty(before);
			Settings.extraLives(lives);
		}
	}

	/**
	 * Getting up saves the game, and that sets the floor's clock back to zero. Whoever fought the hero has to go on
	 * fighting, and not wait for the time at which the clock was before.
	 */
	private static void enemies(NetCheck.Check check, IntFunction<Hero> floors) {
		for (boolean keeper : new boolean[] {true, false}) for (boolean dies : new boolean[] {true, false}) {
			Hero h = open(floors, 6);
			Mob m = keeper ? new AngryShopkeeper(6, false) : new Brute();
			beside(h, m, true);
			int before = strikes(h, m, 200), first = 0, least = 999;
			for (int i = 0; i < 3; i++) {
				if (dies) {
					h.HP = 1;
					h.damage(9000, new Gold());
					rise();
					RealTime.start(true); // as when the floor is shown again
					h.buff(Invisibility.class).detach(); // for three turns nobody sees who has just got up, as in the game
				} else {
					Actor.fixTime(); // as when the game is saved while it goes on
				}
				beside(h, m, false);
				int after = strikes(h, m, 20);
				if (i == 0) first = after;
				least = Math.min(least, after);
				strikes(h, m, 100);
			}
			check.check((keeper ? "a shopkeeper" : "a brute") + " fights on after " + (dies ? "the hero has got up again" : "the game was saved"), before > 50 && least >= 5,
					before + " attacks in 200 turns, then " + first + " in 20 turns, and " + least + " at the least");
		}
	}

	private static void beside(Hero h, Mob m, boolean joins) {
		m.pos = -1;
		for (int o : PathFinder.NEIGHBOURS8) if (Dungeon.level.passable[h.pos + o] && Actor.findChar(h.pos + o) == null) m.pos = h.pos + o;
		if (joins) GameScene.add(m);
		m.state = m.HUNTING;
		m.aggro(h);
		Dungeon.observe();
	}

	/** How often this enemy strikes or casts in so many turns of a hero who only stands there. */
	private static int strikes(Hero h, Mob m, int turns) {
		int n = 0;
		float until = Actor.now() + turns;
		RealTime.takeActs();
		for (int i = 0; i < 100 * turns && Actor.now() < until; i++) {
			h.HP = h.HT = 5000;
			m.HP = m.HT;
			for (Buff b : h.buffs()) if (b.type == Buff.buffType.NEGATIVE && !(b instanceof LostInventory)) b.detach();
			float ready = ((RtMob) m).spdcoop$gate().readyAt();
			RealTime.tick();
			if (((RtMob) m).spdcoop$gate().engaged() && ((RtMob) m).spdcoop$gate().readyAt() != ready) n++;
		}
		return n;
	}

	private static void rise() {
		WndResurrect.instance = null;
		Lives.rise();
	}

	/** Without enemies, with a potion, and away from the stairs. */
	private static Hero open(IntFunction<Hero> floors, int depth) {
		Hero h = floors.apply(depth);
		Level l = Dungeon.level;
		RealTime.start(true);
		for (Mob m : new ArrayList<>(l.mobs)) Actor.remove(m);
		l.mobs.clear();
		new PotionOfHealing().collect();
		PathFinder.buildDistanceMap(h.pos, l.passable);
		int[] far = PathFinder.distance.clone();
		for (int c = 0; c < far.length; c++) if (far[c] == 10 && l.heaps.get(c) == null && !l.avoid[c] && l.traps.get(c) == null) h.pos = c;
		Dungeon.observe();
		return h;
	}
}
