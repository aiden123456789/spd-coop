package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;

/** How many extra lives are left, for a moment in large letters: a line in the log is soon gone. When one was used, the number before gives way to the new one. */
public final class LivesNote extends Group {
	private static final float STAYS = 5, FADES = 1;
	/** Until the old number fades, and how long each of the two takes to go and to come. */
	private static final float OLD = 1.5f, TURN = 0.7f;
	private static final String WORDS = "Extra lives left:";
	/** Kept outside, since the floor may be put on the screen anew just after the hero has got up. */
	private static int lives;
	private static boolean lost;
	private static float since = Float.MAX_VALUE;

	private RenderedTextBlock words, number;

	/** @param used one of them has just been used */
	public static void show(int left, boolean used) {
		lives = left;
		lost = used;
		since = 0;
	}

	@Override
	public void update() {
		super.update();
		float all = STAYS + (lost ? OLD + 2 * TURN : 0);
		if (since < all) since += Game.elapsed;
		if (since >= all) {
			if (words != null) words.visible = number.visible = false;
			return;
		}
		boolean old = lost && since < OLD + TURN;
		String n = Integer.toString(old ? lives + 1 : lives);
		if (words == null) {
			words = text(WORDS);
			number = text(n);
		}
		if (!number.text().equals(n)) number.text(n);
		float wide = words.width() + 4 + number.width(), x = (PixelScene.uiCamera.width - wide) / 2, y = PixelScene.uiCamera.height / 5f;
		words.setPos(x, y);
		number.setPos(x + words.width() + 4, y);
		PixelScene.align(words);
		PixelScene.align(number);
		words.visible = number.visible = true;
		float end = Math.min(1, (all - since) / FADES);
		words.alpha(end);
		number.alpha(Math.max(0, Math.min(end, !lost ? 1 : old ? (OLD + TURN - since) / TURN : (since - OLD - TURN) / TURN)));
	}

	private RenderedTextBlock text(String what) {
		RenderedTextBlock t = PixelScene.renderTextBlock(what, 9);
		t.hardlight(Window.TITLE_COLOR);
		t.camera = PixelScene.uiCamera;
		add(t);
		return t;
	}
}
