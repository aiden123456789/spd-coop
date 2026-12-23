package spdcoop.base.ui;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;

/** The tabs under a window in the colour of that window, and the pictures on tabs of ours. */
public final class TabArt {
	/** The game's tabs, from bright to shaded, and what those colours are in the window above. */
	private static final int[] TAB = {0x393B35, 0x333530, 0x2E2F2A}, WINDOW = {0x3E4039, 0x383A34, 0x32332E};
	private static final String SWORDS = "spdcoop:swords";
	private static final int SIZE = 15, BLADE = 0xD8DBCAFF, SHADE = 0x8F9484FF, EDGE = 0x1B1C19FF;

	private static Pixmap tabs;

	private TabArt() {}

	/** The game's picture of a selected or other tab, or null if this is something else. */
	public static NinePatch tab(Chrome.Type type) {
		if (type == Chrome.Type.TAB_SELECTED) return new NinePatch(chrome(), 65, 22, 8, 13, 3, 7, 3, 5);
		if (type == Chrome.Type.TAB_UNSELECTED) return new NinePatch(chrome(), 75, 22, 8, 13, 3, 7, 3, 5);
		return null;
	}

	/** Made from the player's own copy of the game, again whenever the game has let go of its pictures. */
	private static Pixmap chrome() {
		if (tabs != null && TextureCache.contains(tabs)) return tabs;
		tabs = TextureCache.getBitmap(Assets.Interfaces.CHROME);
		for (int y = 22; y < 35; y++) for (int x = 65; x < 83; x++) {
			int p = tabs.getPixel(x, y);
			for (int i = 0; i < TAB.length; i++) if (p >>> 8 == TAB[i]) tabs.drawPixel(x, y, WINDOW[i] << 8 | p & 0xFF);
		}
		return tabs;
	}

	/** Two crossed swords. */
	public static Image swords() {
		if (!TextureCache.contains(SWORDS)) {
			SmartTexture t = TextureCache.create(SWORDS, 16, 16);
			Pixmap p = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
			p.setBlending(Pixmap.Blending.None);
			for (int pass = 0; pass < 2; pass++) for (boolean flip : new boolean[] {true, false}) {
				for (int i = 0; i < 10; i++) {
					dot(p, flip, 1 + i, 1 + i, pass, BLADE);
					dot(p, flip, 2 + i, 1 + i, pass, SHADE);
				}
				for (int i = -2; i <= 2; i++) dot(p, flip, 10 + i, 10 - i, pass, SHADE);
				dot(p, flip, 12, 12, pass, SHADE);
				dot(p, flip, 13, 13, pass, BLADE);
			}
			t.bitmap(p);
			t.filter(com.watabou.glwrap.Texture.NEAREST, com.watabou.glwrap.Texture.NEAREST);
		}
		Image i = new Image(SWORDS);
		i.frame(0, 0, SIZE, SIZE);
		return i;
	}

	/** First the dark edge of all, then the swords on top. */
	private static void dot(Pixmap p, boolean flip, int x, int y, int pass, int color) {
		if (flip) x = SIZE - 1 - x;
		if (pass == 1) {
			p.drawPixel(x, y, color);
			return;
		}
		for (int[] d : new int[][] {{0, 1}, {1, 0}, {0, -1}, {-1, 0}}) p.drawPixel(x + d[0], y + d[1], EDGE);
	}
}
