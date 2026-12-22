package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Group;

/** The dungeon screen's creature layer, handed over by a mixin while the screen exists. */
public final class GameSceneParts {
	private static Group mobs;

	private GameSceneParts() {}

	public static void mobs(Group layer) { mobs = layer; }
	static boolean showing() { return mobs != null; }

	static void addMobSprite(CharSprite s) {
		if (mobs == null) return;
		mobs.add(s);
		GameScene.sortMobSprites();
	}
}
