package spdcoop.base.ui;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;

/**
 * How large buttons and text are, in whole steps, as everything is drawn from pixels. The game leaves the choice out where it sees
 * room for one size only, like in half of a screen, though its large interface fits into less height than it asks for.
 */
public final class UiScale {
	/** What the large interface needs at least: its inventory beside the status pane, and below the menu. */
	private static final float WIDE = PixelScene.MIN_WIDTH_FULL, HIGH = PixelScene.MIN_HEIGHT_L;

	private UiScale() {}

	/** The largest step that a window of this size has room for. */
	static int most(float width, float height, boolean large) {
		float w = large ? WIDE : width > height ? PixelScene.MIN_WIDTH_L : PixelScene.MIN_WIDTH_P;
		float h = large ? HIGH : width > height ? PixelScene.MIN_HEIGHT_L : PixelScene.MIN_HEIGHT_P;
		return Math.max(2, (int) Math.min(width / w, height / h));
	}

	public static int most() { return Math.max(PixelScene.maxDefaultZoom, most(Game.width, Game.height, SPDSettings.interfaceSize() > 0)); }

	private static int least() { return (int) Math.ceil(2 * Game.density); }

	/** The slider for it, or, while there is one size only, a line that says so. */
	public static Component control(String name) {
		int least = least(), most = most();
		if (least >= most) {
			RedButton only = new RedButton(name + ": " + PixelScene.defaultZoom + "X. A larger window has more.", 6);
			only.enable(false);
			return only;
		}
		OptionSlider s = new OptionSlider(name, least + "X", most + "X", least, most) {
			@Override protected void onChange() { set(getSelectedValue()); }
		};
		Rows.name(s, name);
		s.setSelectedValue(PixelScene.defaultZoom);
		return s;
	}

	/** The dungeon itself stays as large as it was: that is what zooming is for. */
	private static void set(int scale) {
		int was = PixelScene.defaultZoom;
		if (scale == was) return;
		SPDSettings.zoom(SPDSettings.zoom() + was - scale);
		SPDSettings.scale(scale);
		ShatteredPixelDungeon.seamlessResetScene();
	}
}
