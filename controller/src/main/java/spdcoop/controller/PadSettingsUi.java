package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import java.util.Arrays;
import java.util.function.Consumer;
import spdcoop.base.ui.Choice;
import spdcoop.base.ui.Heading;
import spdcoop.base.ui.Rows;

/** The controller's part of Control Settings: one of these belongs to each such tab. */
public final class PadSettingsUi {
	private final RedButton buttons, picture;
	private final Heading heading = new Heading("Controller");
	private final OptionSlider deadZone;
	private final CheckBox vibration, glyphs, sticky;
	private final Choice inventory;

	public PadSettingsUi(Component tab) {
		tab.add(buttons = new RedButton("Controller Buttons") {
			@Override protected void onClick() { Game.scene().addToFront(new WndPadButtons()); }
		});
		tab.add(picture = new RedButton("Show Controller") {
			@Override protected void onClick() { Game.scene().addToFront(new WndPadLayout()); }
		});
		tab.add(heading);
		tab.add(deadZone = new OptionSlider("Stick Dead Zone", "0%", "90%", 0, 18) {
			@Override protected void onChange() { PadSettings.deadZone(getSelectedValue() * 5); }
		});
		deadZone.setSelectedValue(Math.round(PadSettings.deadZone() * 20));
		tab.add(sticky = box("Sticky Aiming Cursor", PadSettings.sticky(), PadSettings::sticky));
		tab.add(vibration = box("Vibration", PadSettings.vibration(), on -> {
			PadSettings.vibration(on);
			SPDSettings.vibration(on); // the game asks this one, and its own switch is not shown
		}));
		tab.add(glyphs = box("Button Hints", PadSettings.glyphs(), PadSettings::glyphs));
		PadSettings.Movement[] ways = PadSettings.Movement.values();
		tab.add(inventory = new Choice("Movement In Inventory", () -> PadSettings.inventory().ordinal(), i -> PadSettings.inventory(ways[i]), Arrays.stream(ways).map(m -> m.label).toArray(String[]::new)));
		Rows.small(deadZone);
	}

	private static CheckBox box(String name, boolean on, Consumer<Boolean> change) {
		CheckBox b = new CheckBox(name) {
			@Override
			protected void onClick() {
				super.onClick();
				change.accept(checked());
			}
		};
		b.checked(on);
		return b;
	}

	/** Everything on the tab from the top. Returns where it ends. */
	public float layout(Rows rows, RedButton keys, OptionSlider hold, OptionSlider pointer) {
		return rows.row(keys, buttons).row(hold).row(heading).row(picture).row(pointer, deadZone).row(vibration, glyphs).row(sticky).row(inventory).bottom();
	}
}
