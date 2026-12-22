package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;

/**
 * Waits for the host to let the player in. With nobody else there they go straight down into the dungeon,
 * otherwise {@link WndLobby} takes over. Closing the window gives up.
 */
final class WndConnecting extends Window {
	private static final int WIDTH = 120;
	private final Arrival arrival;

	WndConnecting(String message, Arrival arrival) {
		this.arrival = arrival;
		RenderedTextBlock text = PixelScene.renderTextBlock(message, 8);
		text.setPos((WIDTH - text.width()) / 2, 4);
		add(text);
		RedButton cancel = new RedButton("Cancel") {
			@Override protected void onClick() { onBackPressed(); }
		};
		cancel.setRect(0, text.bottom() + 6, WIDTH, 16);
		add(cancel);
		resize(WIDTH, (int) cancel.bottom());
	}

	@Override
	public synchronized void update() {
		super.update();
		if (arrival.update()) {
			failed(this, arrival);
		} else if (arrival.party() != null && !arrival.entering()) {
			if (arrival.party().stream().allMatch(arrival::isMe)) {
				arrival.enter();
			} else {
				hide();
				ShatteredPixelDungeon.scene().addToFront(new WndLobby(arrival));
			}
		}
	}

	/** Says why it did not work, if it did not. */
	static void failed(Window w, Arrival arrival) {
		if (arrival.problem() == null || w.parent == null) return;
		w.hide();
		ShatteredPixelDungeon.scene().addToFront(new WndMessage(arrival.problem()));
	}

	@Override
	public void onBackPressed() {
		arrival.giveUp();
		super.onBackPressed();
	}
}
