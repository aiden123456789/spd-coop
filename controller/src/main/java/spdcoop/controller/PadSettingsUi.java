package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import spdcoop.api.Difficulty;
import spdcoop.api.RealTimeToggles;
import com.watabou.noosa.ui.Component;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * The button list, dead zone, vibration and hint rows added under the settings Input tab's own rows.
 * Built once per tab in createChildren, placed in layout; the tab takes the new
 * height through reflection because the field is protected.
 */
public final class PadSettingsUi {
	private static RedButton buttons;
	private static ColorBlock sep;
	private static OptionSlider deadZone;
	private static CheckBox vibration;
	private static CheckBox glyphs;
	private static CheckBox wheel;
	private static CheckBox realTime;
	private static OptionSlider difficulty;
	private static CheckBox circle;
	private static CheckBox track;
	private static Field heightField;

	private PadSettingsUi() {}

	/** {@code tab} is the settings Input tab, passed as Object from the mixin. */
	public static void build(Object tab, RedButton originals) {
		Component t = (Component) tab;
		buttons = new RedButton("Controller buttons") {
			@Override protected void onClick() { Game.scene().addToFront(new WndPadButtons()); }
		};
		t.add(buttons);
		if (originals != null) originals.visible = originals.active = false;
		sep = new ColorBlock(1, 1, 0xFF000000);
		t.add(sep);
		deadZone = new OptionSlider("Stick dead zone", "0", "90", 0, 90) {
			@Override
			protected void onChange() {
				PadSettings.deadZone(getSelectedValue());
			}
		};
		deadZone.setSelectedValue(Math.round(PadSettings.deadZone() * 100));
		t.add(deadZone);
		vibration = new CheckBox("Vibration") {
			@Override
			protected void onClick() {
				super.onClick();
				PadSettings.vibration(checked());
			}
		};
		vibration.checked(PadSettings.vibration());
		t.add(vibration);
		glyphs = new CheckBox("Button hints") {
			@Override
			protected void onClick() {
				super.onClick();
				PadSettings.glyphs(checked());
			}
		};
		glyphs.checked(PadSettings.glyphs());
		t.add(glyphs);
		wheel = new CheckBox("Item wheel, no bar") {
			@Override
			protected void onClick() {
				super.onClick();
				PadSettings.wheel(checked());
				Toolbar.updateLayout();
			}
		};
		wheel.checked(PadSettings.wheel());
		t.add(wheel);
		// only when the real-time mod is installed; turn-based stays the untouched original
		if (RealTimeToggles.get() != null) {
			realTime = new CheckBox("Real time") {
				@Override
				protected void onClick() {
					super.onClick();
					RealTimeToggles.get().setRealTime(checked());
				}
			};
			realTime.checked(RealTimeToggles.get().realTime());
			t.add(realTime);
			difficulty = new OptionSlider("Real-time difficulty", "Easy", "Normal", 0, 1) {
				@Override
				protected void onChange() {
					RealTimeToggles.get().setDifficulty(Difficulty.values()[getSelectedValue()]);
				}
			};
			difficulty.setSelectedValue(RealTimeToggles.get().difficulty().ordinal());
			t.add(difficulty);
			circle = new CheckBox("Turns as a circle") {
				@Override
				protected void onClick() {
					super.onClick();
					RealTimeToggles.get().setTurnCircle(checked());
				}
			};
			circle.checked(RealTimeToggles.get().turnCircle());
			t.add(circle);
			track = new CheckBox("Turn bars and damage") {
				@Override
				protected void onClick() {
					super.onClick();
					RealTimeToggles.get().setTurnTrack(checked());
				}
			};
			track.checked(RealTimeToggles.get().turnTrack());
			t.add(track);
		}
	}

	/** Runs after the tab's own layout, so {@code tab.height()} is its last row's bottom. */
	public static void layout(Object tab, RedButton originals) {
		Component t = (Component) tab;
		if (sep == null || deadZone == null || vibration == null) return;
		float w = t.width();
		float top = t.height() + 1;
		if (originals != null) {
			buttons.setRect(originals.left(), originals.top(), originals.width(), originals.height());
		} else {
			buttons.setRect(0, top + 1, w, 16);
			top = buttons.bottom() + 1;
		}
		sep.size(w, 1);
		sep.x = 0;
		sep.y = top;
		float y = top + 2;
		List<Component> rows = new ArrayList<>(List.of(deadZone, vibration, glyphs, wheel));
		if (realTime != null) rows.addAll(List.of(realTime, difficulty, circle, track));
		setHeight(t, place(rows, w, y));
	}

	/** One below the other, or in two columns where there is room. Returns the bottom of the last one. */
	private static float place(List<Component> rows, float w, float y) {
		boolean wide = w > 200;
		float[] at = {y, y};
		for (Component c : rows) {
			int column = wide && at[1] < at[0] ? 1 : 0;
			float h = c instanceof OptionSlider ? 21 : 16;
			c.setRect(column * (w / 2 + 1), at[column], wide ? w / 2 - 1 : w, h);
			at[column] += h + 1;
		}
		return Math.max(at[0], wide ? at[1] : 0) - 1;
	}

	private static void setHeight(Component t, float h) {
		try {
			if (heightField == null) {
				heightField = Component.class.getDeclaredField("height");
				heightField.setAccessible(true);
			}
			heightField.setFloat(t, h);
		} catch (ReflectiveOperationException ignored) {
			// the tab keeps its natural height; the rows may be clipped
		}
	}
}