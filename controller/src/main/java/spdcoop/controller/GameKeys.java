package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.watabou.input.GameAction;
import com.watabou.input.KeyBindings;
import com.watabou.input.KeyEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Asks the game for one of its own actions, whatever key the player has given it. Each action gets a
 * key that no keyboard has.
 */
public final class GameKeys {
	private static final int FIRST = 7000;
	private static final Map<GameAction, Integer> codes = new HashMap<>();

	private static final GameAction[] SLOTS = {SPDAction.QUICKSLOT_1, SPDAction.QUICKSLOT_2, SPDAction.QUICKSLOT_3,
			SPDAction.QUICKSLOT_4, SPDAction.QUICKSLOT_5, SPDAction.QUICKSLOT_6};

	/** The game goes through the keys now, and breaks if another one comes. */
	private static boolean busy;
	private static final List<KeyEvent> later = new ArrayList<>();

	private GameKeys() {}

	/** A menu that is used with a key can ask for another one. That one comes with the next frame. */
	public static void busy(boolean on) {
		busy = on;
		if (on) return;
		later.forEach(KeyEvent::addKeyEvent);
		later.clear();
	}

	private static void add(KeyEvent e) {
		if (busy) later.add(e);
		else KeyEvent.addKeyEvent(e);
	}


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
		add(new KeyEvent(code, pressed));
	}

	static void tap(GameAction action) {
		send(action, true);
		send(action, false);
	}

	/** One of the codes that menus listen for. */
	static void tapCode(int code) {
		add(new KeyEvent(code, true));
		add(new KeyEvent(code, false));
	}
}
