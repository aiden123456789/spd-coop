package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import spdcoop.api.Difficulty;
import spdcoop.realtime.Settings;

/** Picks the difficulty of the game about to start. A click switches between Easy and Normal. */
public final class DifficultyButton extends StyledButton {
	public static final float WIDTH = 78, HEIGHT = 21;

	public DifficultyButton() {
		super(Chrome.Type.GREY_BUTTON_TR, label(), 7);
		textColor(Window.TITLE_COLOR);
	}

	@Override
	protected void onClick() {
		Difficulty[] all = Difficulty.values();
		Settings.chooseDifficulty(all[(Settings.chosenDifficulty().ordinal() + 1) % all.length]);
		text(label());
	}

	@Override
	protected String hoverText() {
		return Settings.chosenDifficulty() == Difficulty.EASY ? "You get three turns to each enemy turn" : "You and the enemies take turns one for one";
	}

	private static String label() { return "Difficulty: " + (Settings.chosenDifficulty() == Difficulty.EASY ? "Easy" : "Normal"); }
}
