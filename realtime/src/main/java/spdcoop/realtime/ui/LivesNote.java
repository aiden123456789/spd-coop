package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;

/** How many extra lives are left, for a moment in large letters: a line in the log is soon gone. */
public final class LivesNote extends Group {
	private static final float STAYS = 5, FADES = 1;
	/** Kept outside, since the floor may be put on the screen anew just after the hero has got up. */
	private static String line = "";
	private static float left;

	private RenderedTextBlock text;

	public static void show(String what) {
		line = what;
		left = STAYS;
	}

	@Override
	public void update() {
		super.update();
		left = Math.max(0, left - Game.elapsed);
		if (left <= 0) {
			if (text != null) text.visible = false;
			return;
		}
		if (text == null || !text.text().equals(line)) {
			if (text != null) text.killAndErase();
			add(text = PixelScene.renderTextBlock(line, 9));
			text.hardlight(Window.TITLE_COLOR);
			text.camera = PixelScene.uiCamera;
			text.setPos((PixelScene.uiCamera.width - text.width()) / 2, PixelScene.uiCamera.height / 5f);
			PixelScene.align(text);
		}
		text.visible = true;
		text.alpha(Math.min(1, left / FADES));
	}
}
