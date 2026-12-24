package spdcoop.client.split;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;

/** A line at the top of the first player's view, for whoever picks up another controller. */
final class Prompt extends Component {
	private static final float SECONDS = 6;
	private static Prompt shown;
	private static String text;
	private static float left;

	private Prompt(String what) {
		camera = PixelScene.uiCamera;
		RenderedTextBlock t = PixelScene.renderTextBlock(7);
		t.setHightlighting(false);
		t.align(RenderedTextBlock.CENTER_ALIGN);
		t.text(what, Math.min(220, camera.width - 20));
		ColorBlock back = new ColorBlock(t.width() + 10, t.height() + 8, 0xDD000000);
		back.x = (camera.width - back.width()) / 2;
		back.y = camera.height * 0.2f;
		add(back);
		add(t);
		t.setPos(back.x + 5, back.y + 4);
		PixelScene.align(t);
	}

	/** Shows it for a while, instead of whatever is there. */
	static void show(String what) { show(what, SECONDS); }

	static void show(String what, float seconds) {
		if (!what.equals(text)) gone();
		text = what;
		left = seconds;
	}

	static void hide() {
		gone();
		text = null;
	}

	private static void gone() {
		if (shown != null) shown.killAndErase();
		shown = null;
	}

	/** Called on every frame. The screen may have been made anew since the last one. */
	static void frame() {
		if (text == null) return;
		if ((left -= Game.elapsed) <= 0) hide();
		else if (!Game.switchingScene() && Game.scene() instanceof PixelScene s && PixelScene.uiCamera != null && (shown == null || shown.parent != s)) s.addToFront(shown = new Prompt(text));
	}
}
