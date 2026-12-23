package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.RadialMenu;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.input.ControllerHandler;
import com.watabou.input.GameAction;
import com.watabou.input.KeyBindings;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Image;
import com.watabou.utils.Signal;
import spdcoop.realtime.mixin.HealWheelAccess;

/** A wheel that a held key opens. Letting go of the key takes what the wheel points at. */
abstract class QuickWheel extends RadialMenu {
	private final GameAction key;
	private final Signal.Listener<KeyEvent> letGo = this::key;
	private boolean released;

	QuickWheel(String title, String help, GameAction key, String[] names, Image[] icons) {
		super(title, ControllerHandler.controllerActive ? "" : help, names, icons);
		this.key = key;
		((HealWheelAccess) (Object) this).spdcoop$title().align(RenderedTextBlock.CENTER_ALIGN);
		KeyEvent.addKeyListener(letGo); // comes before the window's own, which takes every key
	}

	/** With how many there are, or its charges. */
	static String name(Item item) { return Messages.titleCase(item.title()) + (item.quantity() == 1 && item.status() != null ? " " + item.status() : ""); }

	@Override
	public synchronized void update() {
		super.update();
		if (!released) return;
		released = false;
		int at = ((HealWheelAccess) (Object) this).spdcoop$selected();
		if (at < 0) return; // pointed at nothing yet: it stays open
		hide();
		onSelect(at, false);
	}

	/** Only takes note, as using an item can open a window. */
	private boolean key(KeyEvent e) {
		if (e.pressed || KeyBindings.getActionForKey(e) != key) return false;
		KeyEvent.removeKeyListener(letGo);
		released = true;
		return true;
	}

	@Override
	public void destroy() {
		super.destroy();
		KeyEvent.removeKeyListener(letGo);
	}
}
