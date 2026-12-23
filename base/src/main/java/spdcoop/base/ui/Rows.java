package spdcoop.base.ui;

import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;
import java.util.ArrayList;
import java.util.List;
import spdcoop.base.mixin.OptionSliderAccess;

/** Places what is on a settings tab from the top down, by the same rules on every tab. */
public final class Rows {
	private static final float SLIDER = 21, BUTTON = 16, GAP = 1;
	/** Tabs at least this wide have room for things side by side. */
	private static final float WIDE = 200;

	private final float width;
	private float y;

	public Rows(float width) { this.width = width; }

	/** How wide a window with settings in it is: like the game's own, or what the screen has room for. */
	public static int window() { return (int) Math.min(223, PixelScene.uiCamera.width - 12); }

	public static boolean wide(float width) { return width > WIDE; }

	/** The name of the tab with the line under it. */
	public Rows title(RenderedTextBlock title, ColorBlock line) {
		title.setPos((width - title.width()) / 2, GAP);
		PixelScene.align(title);
		line.size(width, 1);
		line.x = 0;
		line.y = title.bottom() + 3 * GAP;
		y = line.y + 1;
		return this;
	}

	/** These side by side, or one below the other on a narrow screen. Whatever is null is left out. */
	public Rows row(Component... all) {
		List<Component> there = new ArrayList<>();
		for (Component c : all) if (c != null) there.add(c);
		if (there.isEmpty()) return this;
		if (!wide(width)) {
			for (Component c : there) one(c);
			return this;
		}
		float each = (width - 2 * GAP * (there.size() - 1)) / there.size(), x = 0, bottom = y;
		for (Component c : there) {
			c.setRect(x, y + GAP, each, height(c));
			x += each + 2 * GAP;
			bottom = Math.max(bottom, c.bottom());
		}
		y = bottom;
		return this;
	}

	private void one(Component c) {
		c.setRect(0, y + GAP, width, height(c));
		y = c.bottom();
	}

	private static float height(Component c) {
		if (c instanceof Heading) return Heading.HEIGHT;
		if (c instanceof Choice choice) return choice.wanted(BUTTON);
		return c instanceof OptionSlider ? SLIDER : BUTTON;
	}

	/** Leaves this much out, for something that is placed by hand. */
	public Rows space(float much) {
		y += much;
		return this;
	}

	/** Where the last one ends. */
	public float bottom() { return y; }

	/** Gives a slider the small name that long ones always have, so that all of them match. */
	public static void small(OptionSlider... sliders) {
		for (OptionSlider s : sliders) if (s != null) name(s, ((OptionSliderAccess) s).spdcoop$title().text());
	}

	/** Calls a slider something else, in small letters. */
	public static void name(OptionSlider s, String name) {
		OptionSliderAccess a = (OptionSliderAccess) s;
		RenderedTextBlock small = PixelScene.renderTextBlock(name, 6);
		s.remove(a.spdcoop$title());
		a.spdcoop$title(small);
		s.add(small);
	}

	/** Our words for something the game has translated: they are only better in English. */
	public static String words(String theGames, String ours) { return Messages.lang() == Languages.ENGLISH ? ours : theGames; }
}
