package spdcoop.realtime.ui;

import com.badlogic.gdx.graphics.Pixmap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Image;

/** A small empty box, and the same with a green check. The game's own are as big as buttons, and their check is yellow. */
final class CheckBoxArt {
	private static final String NAME = "spdcoop:checkbox";
	static final int WIDTH = 9, HEIGHT = 8;
	private static final int LINE = 0xCACFC2FF, INSIDE = 0x23241FFF, CHECK = 0x44FF44FF, EDGE = 0x0E4A0EFF;
	/** o the box, . its inside, # the check, x the check's dark edge. */
	private static final String[] EMPTY = {
			"         ", "ooooooo  ", "o.....o  ", "o.....o  ", "o.....o  ", "o.....o  ", "o.....o  ", "ooooooo  "};
	private static final String[] CHECKED = {
			"       ##", "ooooox## ", "o...x##  ", "ox.x##o  ", "##x##.o  ", " ####xo  ", "o.##x.o  ", "ooooooo  "};

	private CheckBoxArt() {}

	static Image box(boolean checked) {
		if (!TextureCache.contains(NAME)) {
			SmartTexture t = TextureCache.create(NAME, 32, 8);
			Pixmap p = new Pixmap(32, 8, Pixmap.Format.RGBA8888);
			p.setBlending(Pixmap.Blending.None);
			draw(p, EMPTY, 0);
			draw(p, CHECKED, 16);
			t.bitmap(p);
			t.filter(com.watabou.glwrap.Texture.NEAREST, com.watabou.glwrap.Texture.NEAREST);
		}
		Image i = new Image(NAME);
		i.frame(checked ? 16 : 0, 0, WIDTH, HEIGHT);
		return i;
	}

	private static void draw(Pixmap p, String[] picture, int left) {
		for (int y = 0; y < HEIGHT; y++) for (int x = 0; x < WIDTH; x++) {
			int color = switch (picture[y].charAt(x)) {
				case 'o' -> LINE;
				case '.' -> INSIDE;
				case '#' -> CHECK;
				case 'x' -> EDGE;
				default -> 0;
			};
			p.drawPixel(left + x, y, color);
		}
	}
}
