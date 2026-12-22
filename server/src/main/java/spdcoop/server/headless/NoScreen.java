package spdcoop.server.headless;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

/** A platform with no fonts: text keeps its words and takes no room. */
final class NoScreen extends PlatformSupport {
	@Override public void updateDisplaySize() {}
	@Override public void updateSystemUI() {}
	@Override public RectF getSafeInsets(int level) { return new RectF(); }
	@Override public RectF getDisplayCutout() { return new RectF(); }
	@Override public boolean connectedToUnmeteredNetwork() { return false; }
	@Override public boolean supportsVibration() { return false; }
	@Override public void setupFontGenerators(int pageSize, boolean systemFont) {}
	@Override protected FreeTypeFontGenerator getGeneratorForString(String input) { return null; }
	@Override public String[] splitforTextBlock(String text, boolean multiline) { return new String[] {text}; }
	@Override public BitmapFont getFont(int size, String text, boolean flipped, boolean border) { return null; }
}
