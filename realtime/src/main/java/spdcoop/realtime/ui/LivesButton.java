package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import spdcoop.realtime.Lives;
import spdcoop.realtime.Settings;

/** Says whether the game about to start has extra lives. A click changes it. */
public final class LivesButton extends StyledButton {
	public static final float WIDTH = 62;

	public LivesButton() {
		super(Chrome.Type.GREY_BUTTON_TR, label(), 7);
		textColor(Window.TITLE_COLOR);
	}

	@Override
	protected void onClick() {
		Settings.chooseExtraLives(!Settings.chosenExtraLives());
		text(label());
	}

	@Override
	protected String hoverText() {
		return Settings.chosenExtraLives() ? "When you die you get back up at the stairs, up to " + Lives.EXTRA + " times. Not on boss floors" : "When you die the run is over, unless you have an ankh";
	}

	private static String label() { return "Extra Lives: " + (Settings.chosenExtraLives() ? "On" : "Off"); }
}
