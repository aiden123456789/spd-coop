package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import spdcoop.realtime.Settings;

/** Switches the combat pace on or off for the game about to start on Normal. */
public final class SlowCombatButton extends StyledButton {
	public SlowCombatButton() {
		super(Chrome.Type.GREY_BUTTON_TR, label(), 7);
		textColor(Window.TITLE_COLOR);
	}

	@Override
	protected void onClick() {
		Settings.chooseSlowCombat(!Settings.chosenSlowCombat());
		text(label());
	}

	@Override
	protected String hoverText() {
		return Settings.chosenSlowCombat() ? "Everyone slows down to turns when an enemy is in sight or after you" : "Full speed: enemies step and attack as fast as you walk, and so do you";
	}

	private static String label() { return "Slow combat: " + (Settings.chosenSlowCombat() ? "On" : "Off"); }
}
