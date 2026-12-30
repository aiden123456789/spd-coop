package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndResurrect;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import java.util.ArrayList;
import java.util.function.IntFunction;
import spdcoop.api.Difficulty;
import spdcoop.realtime.Lives;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.Settings;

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
			check.check("on easy they keep everything, and a new run has all its lives", h.isAlive() && h.buff(LostInventory.class) == null && h.belongings.getItem(PotionOfHealing.class) != null && Lives.used == 1, "" + Lives.used);

			h = open(floors, 2);
			Ankh ankh = new Ankh();
			ankh.bless();
			ankh.collect();
			h.damage(9000, new Gold());
			check.check("a blessed ankh goes first", h.isAlive() && Lives.used == 0 && h.belongings.getItem(Ankh.class) == null, h.HP + " " + Lives.used);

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
			Settings.difficulty(before);
			Settings.extraLives(lives);
		}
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
