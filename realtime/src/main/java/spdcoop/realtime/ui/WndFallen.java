package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndResurrect;
import com.watabou.noosa.Game;
import spdcoop.api.Difficulty;
import spdcoop.realtime.Lives;
import spdcoop.realtime.Settings;

/** The hero has fallen while the player is alone, and has an extra life to get up with. */
public final class WndFallen extends Window {
	private static final int WIDTH = 120, GAP = 3, BUTTON = 18;

	public WndFallen() {
		WndResurrect.instance = this; // for the game this is the same as an ankh: the run is not over yet
		RenderedTextBlock title = PixelScene.renderTextBlock("You Have Fallen", 9);
		title.hardlight(TITLE_COLOR);
		title.setPos((WIDTH - title.width()) / 2, GAP);
		PixelScene.align(title);
		add(title);
		int left = Lives.EXTRA - Lives.used;
		boolean keeps = Settings.difficulty() == Difficulty.EASY || Dungeon.hero.buff(LostInventory.class) != null;
		RenderedTextBlock text = PixelScene.renderTextBlock("You have _" + (left == 1 ? "1 extra life" : left + " extra lives") + "_ left. One of them takes you back to the stairs with half your health."
				+ (keeps ? "" : "\n\nYou keep your weapon and armor. The rest of your things wait in a backpack where you fell."), 6);
		text.maxWidth(WIDTH);
		text.setPos(0, title.bottom() + GAP);
		add(text);
		RedButton up = new RedButton(left == 1 ? "Use Your Last Extra Life" : "Use An Extra Life") {
			@Override
			protected void onClick() {
				hide();
				Lives.begin();
				InterlevelScene.mode = InterlevelScene.Mode.RESURRECT;
				Game.switchScene(InterlevelScene.class);
			}
		};
		up.setRect(0, text.bottom() + 2 * GAP, WIDTH, BUTTON);
		add(up);
		resize(WIDTH, (int) up.bottom());
	}

	@Override
	public void destroy() {
		super.destroy();
		WndResurrect.instance = null;
	}

	/** There is nothing to go back to. */
	@Override
	public void onBackPressed() {}
}
