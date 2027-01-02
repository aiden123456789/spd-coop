package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndResurrect;
import com.watabou.noosa.Game;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;
import spdcoop.api.Difficulty;
import spdcoop.realtime.ui.LivesNote;
import spdcoop.realtime.ui.WndFallen;

/**
 * Extra lives for whoever plays alone. They work as in a network game, where the server counts them: back at the stairs with half
 * their health, with everything on Easy, and otherwise with weapon and armour while the rest waits in a backpack where they fell.
 * An ankh goes first, and on a boss floor there are none.
 */
public final class Lives {
	/** How many a hero has. */
	public static final int EXTRA = 3;
	/** Under this name a saved game says how many are used up. */
	public static final String USED = "spdcoop_lives_used";
	private static final String LEFT = "Extra lives left: ";

	/** Shows the window for it. Checks have none, and without this nobody gets up. */
	public static Runnable ask = () -> Game.runOnRenderThread(() -> GameScene.show(new WndFallen()));

	/** Of the run that is played alone. */
	public static int used;
	/** The next change of scene gets the hero up. */
	private static boolean rising;
	/** What the player is told once the floor is on the screen again. There is no log until then. */
	private static String news = "";

	private Lives() {}

	/** "Extra lives left: 2 of 3." */
	public static String words(int left) { return LEFT + left + " of " + EXTRA + "."; }

	private static final String TOOK = "That took one extra life. ";

	/** The same for who has just used one. */
	public static String spent(int left) { return TOOK + words(left); }

	/** Shows it if a line that the host sends for the log says {@link #words}. */
	public static void told(String line) {
		int at = line.indexOf(LEFT);
		if (at < 0) return;
		try {
			String rest = line.substring(at + LEFT.length());
			LivesNote.show(Integer.parseInt(rest.substring(0, rest.indexOf(' '))), line.contains(TOOK));
		} catch (RuntimeException e) {
			// another host says it in other words
		}
	}

	/** Whether this hero, who has no health left and no ankh, can get up by themselves. */
	public static boolean offers() {
		return ask != null && RealTime.replica == null && !RealTime.inRoom() && Dungeon.level != null && Settings.extraLives() && used < EXTRA
				&& !Dungeon.daily && !Dungeon.dailyReplay && !Dungeon.bossLevel() && !Dungeon.level.locked;
	}

	/** Instead of the end of the run. The same steps as for an ankh that has to ask what to keep. */
	public static void fall(Hero h, Object cause) {
		h.interrupt();
		WndResurrect.instance = new Object(); // so that the run is neither deleted nor ranked
		ask.run();
		if (cause instanceof Hero.Doom d) d.onDeath(); // says what it was
	}

	/** Why the run is over although the player has extra lives, or null. */
	public static String none() {
		if (RealTime.replica != null || RealTime.inRoom() || Dungeon.level == null || !Settings.extraLives() || Dungeon.daily || Dungeon.dailyReplay) return null;
		if (used >= EXTRA) return "You have no extra lives left.";
		return Dungeon.bossLevel() || Dungeon.level.locked ? "Extra lives do not work on a boss floor." : null;
	}

	public static void begin() { rising = true; }

	/** True once if {@link #begin} was called. */
	public static boolean begun() {
		boolean was = rising;
		rising = false;
		return was;
	}

	/** Puts the hero back at the stairs. Runs while the screen between two floors shows. */
	public static void rise() {
		Hero h = Dungeon.hero;
		Level level = Dungeon.level;
		Mob.holdAllies(level);
		int fell = h.pos;
		boolean easy = Settings.difficulty() == Difficulty.EASY, out = h.buff(LostInventory.class) != null; // an earlier backpack still waits
		for (Item i : h.belongings)
			if (i != null && (easy && !out || i == h.belongings.weapon || i == h.belongings.armor)) i.keptThoughLostInvent = true;
		h.resurrect();
		if (easy && !out) {
			Buff lost = h.buff(LostInventory.class);
			if (lost != null) lost.detach();
			for (Item i : h.belongings) if (i != null) i.keptThoughLostInvent = false;
			h.updateHT(false);
		} else if (!out) {
			level.drop(new LostBackpack(), fell);
			Notes.add(Notes.Landmark.LOST_PACK);
		}
		h.HP = Math.max(1, h.HT / 2);
		LevelTransition stairs = level.getTransition(null);
		h.pos = -1; // their own body is not in the way
		h.pos = free(level, stairs == null ? fell : stairs.cell());
		used++;
		news = "You are back on your feet." + (out ? " The rest of your things are still in your backpack, where it was." : easy ? "" : " The rest of your things are in your backpack, where you fell.");
		Dungeon.switchLevel(level, h.pos);
	}

	/** The free cell with the shortest way from this one. */
	private static int free(Level level, int at) {
		PathFinder.buildDistanceMap(at, BArray.or(level.passable, level.avoid, null));
		int best = at, least = Integer.MAX_VALUE;
		for (int c = 0; c < level.length(); c++) {
			if (PathFinder.distance[c] >= least || !level.passable[c] || level.avoid[c] || Actor.findChar(c) != null) continue;
			least = PathFinder.distance[c];
			best = c;
		}
		return best;
	}

	/** The floor is on the screen. */
	public static void shown() {
		if (news.isEmpty()) return;
		GLog.p(news);
		news = "";
		String line = spent(EXTRA - used);
		if (used < EXTRA) GLog.h(line);
		else GLog.w(line);
		LivesNote.show(EXTRA - used, true);
	}
}
