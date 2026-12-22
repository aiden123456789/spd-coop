package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;

/** The way into multiplayer, made like the title screen's own buttons. */
public final class TitleButton extends StyledButton {
	private static final float GAP = 2;

	public TitleButton() {
		super(Chrome.Type.GREY_BUTTON_TR, "Multiplayer");
		icon(HeroSprite.avatar(WndMultiplayer.heroClass(), 0));
	}

	@Override protected void onClick() { ShatteredPixelDungeon.scene().addToFront(new WndMultiplayer()); }

	/**
	 * Wide screens have no room for a fourth row, so the three rows are shared out again: the two
	 * ways to play on top, then support, rankings and journal, then the four small ones.
	 */
	public void joinWide(StyledButton play, StyledButton support, StyledButton rankings, StyledButton journal,
			StyledButton settings, StyledButton news, StyledButton changes, StyledButton about) {
		float left = play.left(), width = support.right() - left, height = play.height();
		float quarter = (float) Math.floor((width - 3 * GAP) / 4);
		setRect(support.left(), support.top(), support.width(), height);
		float second = rankings.top(), third = settings.top();
		support.setRect(left, second, play.width(), height);
		journal.setRect(left + width - quarter, second, quarter, height);
		rankings.setRect(journal.left() - GAP - quarter, second, quarter, height);
		StyledButton[] small = {settings, news, changes, about};
		for (int i = 0; i < small.length; i++) small[i].setRect(left + i * (quarter + GAP), third, quarter, height);
	}

	/** Tall screens get one more full row under "Enter the Dungeon". Rows shrink a little where the screen is short. */
	public void joinTall(float bottom, StyledButton play, StyledButton support, StyledButton... pairs) {
		float left = play.left(), width = play.width(), half = pairs[0].width();
		int rows = 3 + pairs.length / 2;
		float gap = support.top() - play.bottom();
		float height = Math.min(play.height(), (float) Math.floor((bottom - play.top() - (rows - 1) * GAP) / rows));
		gap = Math.max(GAP, Math.min(gap, (float) Math.floor((bottom - play.top() - rows * height) / (rows - 1))));
		float y = play.top();
		for (StyledButton b : new StyledButton[] {play, this, support}) {
			b.setRect(left, y, width, height);
			y += height + gap;
		}
		for (int i = 0; i < pairs.length; i++) {
			pairs[i].setRect(i % 2 == 0 ? left : left + half + GAP, y, half, height);
			if (i % 2 == 1) y += height + gap;
		}
	}
}
