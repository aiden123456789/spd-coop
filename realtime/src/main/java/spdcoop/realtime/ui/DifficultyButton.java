package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import spdcoop.api.Difficulty;
import spdcoop.realtime.Settings;

/** Picks the difficulty of the game about to start. A click goes on to the next one. */
public final class DifficultyButton extends StyledButton {
	public static final float WIDTH = 70, HEIGHT = 21;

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
		return switch (Settings.chosenDifficulty()) {
			case EASY -> "Goes by turns in a fight, but enemies attack only every third turn. You keep all your things when you respawn";
			case NORMAL -> "Slows down to turns in a fight, one of yours for one of theirs";
		};
	}

	private static String label() { return "Difficulty: " + Settings.chosenDifficulty().label; }
}
