package spdcoop.client;

import com.badlogic.gdx.graphics.Pixmap;
import com.watabou.glwrap.Texture;
import com.shatteredpixel.shatteredpixeldungeon.effects.BannerSprites;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Image;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

/** The name of this game on the title screen: Pixel Dungeon Together. By Aiden, out of the letters of the game's own title, which is GPL 3 as well. */
public final class Title {
	private static final Object KEY = Title.class;

	private Title() {}

	/** What the game shows there, or null if that is no part of the title. */
	public static Image get(BannerSprites.Type what) {
		return switch (what) {
			case TITLE_LAND -> part(29, 27, 240, 57);
			case TITLE_PORT -> part(328, 25, 180, 90);
			case TITLE_GLOW_LAND, TITLE_GLOW_PORT -> part(508, 2, 1, 1); // ours has no glow
			default -> null;
		};
	}

	private static Image part(int left, int top, int across, int down) {
		return new Image(texture()) {
			{
				frame(left, top, across, down);
				// The picture stays as it is and is only drawn smaller where it does not fit.
				float room = Camera.main.width;
				if (width > room) {
					height *= room / width;
					width = room;
					updateVertices();
				}
			}
		};
	}

	private static SmartTexture texture() {
		if (TextureCache.contains(KEY)) return TextureCache.get(KEY);
		try (InputStream in = Title.class.getResourceAsStream("/spdcoop/title.png")) {
			if (in == null) throw new IOException("no title.png");
			byte[] b = in.readAllBytes();
			Pixmap read = new Pixmap(b, 0, b.length);
			SmartTexture t = TextureCache.create(KEY, read.getWidth(), read.getHeight());
			t.bitmap.setBlending(Pixmap.Blending.None);
			t.bitmap.drawPixmap(read, 0, 0);
			t.filter(Texture.NEAREST, Texture.NEAREST);
			read.dispose();
			return t;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
