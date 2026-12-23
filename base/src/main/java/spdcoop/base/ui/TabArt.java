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
	private static final int SIZE = 15, BLADE = 0x9DA68AFF, EDGE = 0x23241FFF;
	private static final String[] PICTURE = {
			"#.........#", "##.......##", ".##.....##.", "..##...##..", "...##.##...", "....###....",
			".#.##.##.#.", ".###...###.", "..##...##..", ".#.#...#.#.", "#.........#"};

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
			for (int pass = 0; pass < 2; pass++) for (int y = 0; y < PICTURE.length; y++) for (int x = 0; x < PICTURE[y].length(); x++) {
				if (PICTURE[y].charAt(x) != '#') continue;
				// First the dark edge of all, then the swords on top.
				p.setColor(pass == 0 ? EDGE : BLADE);
				if (pass == 0) p.fillRectangle(x + 1, y + 1, 3, 3);
				else p.drawPixel(x + 2, y + 2);
			}
			t.bitmap(p);
			t.filter(com.watabou.glwrap.Texture.NEAREST, com.watabou.glwrap.Texture.NEAREST);
		}
		Image i = new Image(SWORDS);
		i.frame(0, 0, SIZE, SIZE);
		return i;
	}
}
