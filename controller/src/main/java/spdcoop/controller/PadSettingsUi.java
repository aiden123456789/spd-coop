package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;
import java.lang.reflect.Field;

/**
 * The dead zone and vibration rows added under the settings Input tab's own rows.
 * Built once per tab in createChildren, placed in layout; the tab takes the new
 * height through reflection because the field is protected.
 */
public final class PadSettingsUi {
	private static ColorBlock sep;
	private static OptionSlider deadZone;
	private static CheckBox vibration;
	private static Field heightField;

	private PadSettingsUi() {}

	/** {@code tab} is the settings Input tab, passed as Object from the mixin. */
	public static void build(Object tab) {
		Component t = (Component) tab;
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
	}

	/** Runs after the tab's own layout, so {@code tab.height()} is its last row's bottom. */
	public static void layout(Object tab) {
		Component t = (Component) tab;
		if (sep == null || deadZone == null || vibration == null) return;
		float w = t.width();
		float top = t.height() + 1;
		sep.size(w, 1);
		sep.x = 0;
		sep.y = top;
		float y = top + 2;
		if (w > 200) {
			deadZone.setRect(0, y, w / 2 - 1, 21);
			vibration.setRect(w / 2 + 1, y, w / 2 - 1, 16);
		} else {
			deadZone.setRect(0, y, w, 21);
			vibration.setRect(0, y + 22, w, 16);
		}
		setHeight(t, w > 200 ? Math.max(deadZone.bottom(), vibration.bottom()) : vibration.bottom());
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