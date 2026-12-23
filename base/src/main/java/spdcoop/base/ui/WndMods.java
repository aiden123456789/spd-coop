package spdcoop.base.ui;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.BitmapText;
import com.watabou.utils.DeviceCompat;
import java.awt.Desktop;
import java.net.URI;
import java.util.List;

/** Every mod that is installed, its version, and whether a newer one is out. */
public final class WndMods extends Window {
	private static final int WIDTH = 190, ROW = 16, GAP = 1;
	private static final int NAME_GREY = 0xE0E0E0, GREY = 0x888888, GREEN = 0x8FD08A, YELLOW = 0xF2C05C;
	/** The columns: the name on the left, the version by the middle, the news on the right. */
	private static final int NAME_MAX = 84, VERSION_AT = 92, GET_IT = 38;

	private final List<Mods.Entry> entries = Mods.installed();
	private final BitmapText[] news = new BitmapText[entries.size()];
	private final RedButton[] getIt = new RedButton[entries.size()];
	private final float[] rowTop = new float[entries.size()];
	private RenderedTextBlock footer;
	private int seen = UpdateCheck.changed();
	private float y;

	public WndMods() {
		RenderedTextBlock title = PixelScene.renderTextBlock("Mods", 9);
		title.hardlight(TITLE_COLOR);
		title.setPos((WIDTH - title.width()) / 2, 2);
		add(title);
		y = title.bottom() + 2 * GAP;
		for (int i = 0; i < entries.size(); i++) row(i);
		y += GAP;
		add(footer = note());
		placeFooter();
		RedButton check = new RedButton("Check Now", 7) {
			@Override protected void onClick() { UpdateCheck.start(); }
		};
		check.setRect(0, y, WIDTH, ROW);
		y += ROW + GAP;
		resize(WIDTH, (int) (y - GAP));
		refresh();
	}

	private void row(int i) {
		Mods.Entry e = entries.get(i);
		rowTop[i] = y;
		BitmapText name = fit(e.name, NAME_GREY, NAME_MAX);
		name.x = 4;
		name.y = y + (ROW - name.height()) / 2;
		add(name);
		BitmapText version = text("v" + e.version, GREY);
		version.x = VERSION_AT - version.width();
		version.y = y + (ROW - version.height()) / 2;
		add(version);
		getIt[i] = new RedButton("Get It", 6) {
			@Override protected void onClick() { open(e.page); }
		};
		getIt[i].setRect(WIDTH - GET_IT - 2, y + 1, GET_IT, ROW - 2);
		add(getIt[i]);
		y += ROW + GAP;
	}

	/** What the row says now, and where. Called once at the start and after every check. */
	private void refresh() {
		for (int i = 0; i < entries.size(); i++) {
			Mods.Entry e = entries.get(i);
			boolean out = UpdateCheck.out(e);
			String words = !UpdateCheck.checked() ? "Not Checked" : out ? "v" + UpdateCheck.latest(e) + " Is Out" : "Up To Date";
			int color = !UpdateCheck.checked() ? GREY : out ? YELLOW : GREEN;
			if (news[i] != null) remove(news[i]);
			news[i] = text(words, color);
			float right = out ? WIDTH - GET_IT - 6 : WIDTH - 4;
			news[i].x = right - news[i].width();
			news[i].y = rowTop[i] + (ROW - news[i].height()) / 2;
			add(news[i]);
			getIt[i].visible = out && e.page != null;
		}
		if (footer != null) remove(footer);
		footer = note();
		add(footer);
		placeFooter();
	}

	private void placeFooter() {
		footer.setPos((WIDTH - footer.width()) / 2, y);
		PixelScene.align(footer);
		y = footer.bottom() + GAP;
	}

	private RenderedTextBlock note() {
		RenderedTextBlock f = PixelScene.renderTextBlock("Get It opens the download page.", 6);
		f.hardlight(GREY);
		return f;
	}

	private static BitmapText text(String s, int color) {
		BitmapText t = new BitmapText(s, PixelScene.pixelFont);
		t.measure();
		t.hardlight(color);
		return t;
	}

	/** The same, but cut short with a dot if it would run into the next column. */
	private static BitmapText fit(String s, int color, float max) {
		BitmapText t = text(s, color);
		while (t.width() > max && s.length() > 1) {
			s = s.substring(0, s.length() - 1);
			t = text(s + ".", color);
		}
		return t;
	}

	private static void open(String page) {
		if (page == null || !DeviceCompat.isDesktop() || !Desktop.isDesktopSupported()) return;
		try {
			Desktop.getDesktop().browse(new URI(page));
		} catch (Exception e) {
			// the page could not be opened; there is nothing else to do about it
		}
	}

	@Override
	public void update() {
		super.update();
		if (UpdateCheck.changed() != seen) {
			seen = UpdateCheck.changed();
			refresh();
		}
	}
}