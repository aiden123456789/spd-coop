package spdcoop.soundtrack;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AlchemyScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AmuletScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.Scene;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.GameSettings;
import java.util.ConcurrentModificationException;
import java.util.Random;

/**
 * The better soundtrack's switch, and its link to the game. While it is on, the game's own music player
 * is kept disabled: it still notes what it would play, so switching back brings the right piece.
 */
public final class Soundtrack {
	private static final String KEY = "spdcoop_better_soundtrack";

	private static final Speakers SPEAKERS = new Speakers();
	private static final Score SCORE = new Score(SPEAKERS, new Random());
	private static final BossWatch BOSSES = new BossWatch();
	private static BossWatch.Boss lastBoss = BossWatch.Boss.NONE;
	/** Whether the player has music on at all. */
	private static boolean music = true;

	private Soundtrack() {}

	public static boolean on() { return GameSettings.getBoolean(KEY, false); }

	public static void on(boolean on) {
		GameSettings.put(KEY, on);
		if (!on) SCORE.clear();
		Music.INSTANCE.enable(music); // comes back through gameMusic
	}

	/** The game switches its music on or off. Returns whether its own player should be. */
	public static boolean gameMusic(boolean on) {
		music = on;
		return on && !on();
	}

	/**
	 * Every frame.
	 * @param ordinary whether the game would now play a region's or the menu's ordinary tracks. On a boss's
	 *                 floor it does so only once the boss is dead.
	 */
	public static void update(float volume, boolean paused, boolean ordinary) {
		Score.Where where = where();
		BossWatch.Boss boss = BossWatch.Boss.NONE;
		if (where == Score.Where.DUNGEON) boss = boss(ordinary); // also while off, to be right when switched on
		else if (where == Score.Where.MENU) BOSSES.forget();
		if (!on()) return;
		SPEAKERS.follow(music ? volume : 0, paused);
		if (!paused) SCORE.tick(Math.min(0.2f, Gdx.graphics.getDeltaTime()), where, Dungeon.depth, boss);
	}

	/**
	 * The game plays one of its short sounds, at this volume (0 if they are off). Returns whether ours takes
	 * its place. While the better soundtrack is off, none does.
	 */
	public static boolean replaces(Object id, float volume) {
		if (!(id instanceof String) || !on()) return false;
		if (id.equals(Assets.Sounds.CLICK)) {
			if (where() != Score.Where.MENU) return false; // only the menu has a button sound of its own
			SPEAKERS.effect("button_press.ogg", volume);
			return true;
		}
		if (id.equals(Assets.Sounds.SECRET)) {
			SPEAKERS.effect("search_noise.ogg", volume);
			return true;
		}
		if (id.equals(Assets.Sounds.DESCEND)) {
			// An ability of the Duelist uses the same sound; the mode is set only while a floor is being entered.
			if (InterlevelScene.mode != InterlevelScene.Mode.DESCEND && InterlevelScene.mode != InterlevelScene.Mode.FALL) return false;
			SCORE.arrived();
			return true;
		}
		return false;
	}

	public static void close() {
		SCORE.clear();
		SPEAKERS.close();
	}

	private static Score.Where where() {
		Scene s = Game.scene();
		if (s instanceof GameScene) return Dungeon.level != null && Dungeon.hero != null ? Score.Where.DUNGEON : Score.Where.BETWEEN;
		if (s == null || s instanceof InterlevelScene || s instanceof AlchemyScene || s instanceof AmuletScene) return Score.Where.BETWEEN;
		return Score.Where.MENU;
	}

	private static BossWatch.Boss boss(boolean ordinary) {
		Level level = Dungeon.level;
		boolean bossFloor = Dungeon.bossLevel() && Dungeon.branch == 0 && !Statistics.amuletObtained;
		boolean here = false, inSight = false;
		if (bossFloor) {
			try {
				for (Mob m : level.mobs) {
					if (!m.isAlive() || !Char.hasProp(m, Char.Property.BOSS)) continue;
					here = true;
					if (m.pos >= 0 && m.pos < level.heroFOV.length && level.heroFOV[m.pos]) inSight = true;
				}
			} catch (ConcurrentModificationException e) {
				return lastBoss; // turn-based rules run beside the window; the next frame looks again
			}
		}
		return lastBoss = BOSSES.look(level, bossFloor, ordinary, level.locked, here, inSight);
	}
}
