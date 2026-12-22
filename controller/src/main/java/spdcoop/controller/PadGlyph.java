package spdcoop.controller;

import com.badlogic.gdx.graphics.Pixmap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Texture;
import com.watabou.noosa.Image;
import spdcoop.controller.logic.GlyphArt;
import spdcoop.controller.logic.PadNames;

/** The picture of a controller button, as {@link GlyphArt} draws it. */
final class PadGlyph extends Image {
	private PadGlyph(SmartTexture t) { super(t); }

	/** Null when there is nothing to show. */
	static PadGlyph of(String input, PadNames.Family family, boolean known) {
		int[][] art = GlyphArt.draw(input, family, known);
		if (art == null) return null;
		String key = "spdcoop-pad-" + input + family + known;
		if (TextureCache.contains(key)) return new PadGlyph(TextureCache.get(key));
		SmartTexture t = TextureCache.create(key, art[0].length, art.length);
		t.bitmap.setBlending(Pixmap.Blending.None);
		for (int y = 0; y < art.length; y++)
			for (int x = 0; x < art[y].length; x++) t.bitmap.drawPixel(x, y, art[y][x] << 8 | art[y][x] >>> 24); // ARGB to RGBA
		t.filter(Texture.NEAREST, Texture.NEAREST);
		return new PadGlyph(t);
	}
}
