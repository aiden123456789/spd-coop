package spdcoop.client;

import com.badlogic.gdx.Input;
import com.watabou.input.GameAction;

/** The key that opens the chat, in the game's own list of keys. */
public final class ChatKey extends GameAction {
	public static final GameAction ACTION = new ChatKey();
	public static final int DEFAULT = Input.Keys.Y;

	private ChatKey() { super("spdcoop_chat"); }
}
