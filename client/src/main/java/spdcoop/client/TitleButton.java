package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.watabou.noosa.Scene;

/** The way into multiplayer, and the place a network game's end is explained. */
public final class TitleButton {
	private TitleButton() {}

	public static void addTo(Scene title) {
		StyledButton b = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Multiplayer", 8) {
			@Override protected void onClick() { title.addToFront(new WndMultiplayer()); }
		};
		// The top left corner is free in both orientations; the exit button has the right one.
		b.setRect(2, 2, b.reqWidth() + 6, 18);
		title.add(b);
		String notice = NetGame.takeNotice();
		if (notice != null) title.addToFront(new WndMessage(notice));
	}
}
