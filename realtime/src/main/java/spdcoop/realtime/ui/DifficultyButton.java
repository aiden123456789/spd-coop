package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import spdcoop.api.Difficulty;
import spdcoop.realtime.Settings;

/** Picks the difficulty of the game about to start. A click switches between Easy and Normal. Only Normal has a choice of pace. */
public final class DifficultyButton extends StyledButton {
	public static final float WIDTH = 78, HEIGHT = 21;

	private final Runnable changed;

	/** {@code changed} runs after every switch. */
	public DifficultyButton(Runnable changed) {
		super(Chrome.Type.GREY_BUTTON_TR, label(), 7);
		textColor(Window.TITLE_COLOR);
		this.changed = changed;
	}

	@Override
	protected void onClick() {
		Difficulty[] all = Difficulty.values();
		Settings.chooseDifficulty(all[(Settings.chosenDifficulty().ordinal() + 1) % all.length]);
		text(label());
		changed.run();
	}

	@Override
	protected String hoverText() {
		return Settings.chosenDifficulty() == Difficulty.EASY ? "Full speed. You are faster than the enemies, and they attack a third as often" : "You and the enemies take turns one for one";
	}

	private static String label() { return "Difficulty: " + (Settings.chosenDifficulty() == Difficulty.EASY ? "Easy" : "Normal"); }
}
