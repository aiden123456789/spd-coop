package spdcoop.quickslots;

import com.watabou.input.GameAction;

/**
 * A key binding for quickslots beyond the game's six. Making one registers it with the game, so it
 * shows in Key Bindings like the original's own.
 */
public final class QuickSlotAction extends GameAction {
	public QuickSlotAction(String name) { super(name); }
}