package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.watabou.input.GameAction;
import com.watabou.input.KeyBindings;
import com.watabou.input.KeyEvent;
import java.util.HashMap;
import java.util.Map;

/**
 * Asks the game for one of its own actions, whatever key the player has given it. Each action gets a
 * key that no keyboard has.
 */
final class GameKeys {
	private static final int FIRST = 7000;
	private static final Map<GameAction, Integer> codes = new HashMap<>();

	private static final GameAction[] SLOTS = {SPDAction.QUICKSLOT_1, SPDAction.QUICKSLOT_2, SPDAction.QUICKSLOT_3,
			SPDAction.QUICKSLOT_4, SPDAction.QUICKSLOT_5, SPDAction.QUICKSLOT_6};

	private GameKeys() {}

	/** The action of a quickslot, or null when no such slot has one (the quickslots mod may be absent). */
	static GameAction slot(int n) {
		if (n >= 0 && n < SLOTS.length) return SLOTS[n];
		String name = "quickslot_" + (n + 1);
		for (GameAction action : GameAction.allActions()) if (action.name().equals(name)) return action;
		return null;
	}

	static void send(GameAction action, boolean pressed) {
		if (action == null) return;
		int code = codes.computeIfAbsent(action, a -> {
			int c = FIRST + codes.size();
			KeyBindings.addHardBinding(c, a);
			return c;
		});
		KeyEvent.addKeyEvent(new KeyEvent(code, pressed));
	}

	static void tap(GameAction action) {
		send(action, true);
		send(action, false);
	}

	/** One of the codes that menus listen for. */
	static void tapCode(int code) {
		KeyEvent.addKeyEvent(new KeyEvent(code, true));
		KeyEvent.addKeyEvent(new KeyEvent(code, false));
	}
}
