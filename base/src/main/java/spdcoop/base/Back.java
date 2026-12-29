package spdcoop.base;

import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.StartScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;

/** Where going back leads in the menus. */
public final class Back {
	private Back() {}

	/** From the heroes to the saved games. Without any, that screen was never shown. */
	public static void fromHeroes() {
		if (GamesInProgress.checkAll().isEmpty()) ShatteredPixelDungeon.switchScene(TitleScene.class);
		else ShatteredPixelDungeon.switchNoFade(StartScene.class);
	}
}
