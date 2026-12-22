package spdcoop.client;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.input.PointerEvent;

/** The chat while playing. The dungeon goes on behind it. */
final class WndChat extends Window {
	private static final int WIDTH = 150, HEIGHT = 96;

	WndChat() {
		ChatPane chat = new ChatPane(NetGame::chat, this::hide);
		add(chat);
		resize(WIDTH, HEIGHT);
		chat.setRect(0, 0, WIDTH, HEIGHT);
		PointerEvent.clearKeyboardThisPress = false;
	}

	/** The field takes every key, Escape too. */
	@Override
	public synchronized void update() {
		super.update();
		if (parent != null && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) hide();
	}
}
