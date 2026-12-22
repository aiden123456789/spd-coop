package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import spdcoop.api.Difficulty;
import spdcoop.api.RealTimeToggles;
import com.watabou.noosa.ui.Component;
import java.lang.reflect.Field;

/**
 * The button list, dead zone and vibration rows added under the settings Input tab's own rows.
 * Built once per tab in createChildren, placed in layout; the tab takes the new
 * height through reflection because the field is protected.
 */
public final class PadSettingsUi {
	private static RedButton buttons;
	private static ColorBlock sep;
	private static OptionSlider deadZone;
	private static CheckBox vibration;
	private static CheckBox realTime;
	private static OptionSlider difficulty;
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
		float h;
		if (w > 200) {
			deadZone.setRect(0, y, w / 2 - 1, 21);
			vibration.setRect(w / 2 + 1, y, w / 2 - 1, 16);
			if (realTime != null) {
				realTime.setRect(0, y + 23, w / 2 - 1, 16);
				difficulty.setRect(w / 2 + 1, y + 23, w / 2 - 1, 21);
			}
			h = Math.max(deadZone.bottom(), vibration.bottom());
			if (realTime != null) h = Math.max(h, difficulty.bottom());
		} else {
			deadZone.setRect(0, y, w, 21);
			vibration.setRect(0, y + 22, w, 16);
			if (realTime != null) {
				realTime.setRect(0, y + 44, w, 16);
				difficulty.setRect(0, y + 61, w, 21);
			}
			h = realTime != null ? difficulty.bottom() : vibration.bottom();
		}
		setHeight(t, h);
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