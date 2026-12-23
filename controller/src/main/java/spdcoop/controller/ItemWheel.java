package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RadialMenu;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndKeyBindings;
import com.watabou.input.ControllerHandler;
import com.watabou.input.GameAction;
import com.watabou.input.KeyBindings;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.Signal;
import spdcoop.controller.mixin.WheelAccess;

/**
 * The quickslots as a wheel, for playing without the row of them. Unlike the original's wheel it opens at
 * once, also while the hero is busy, and holding its key, pointing and letting go uses the item.
 */
public final class ItemWheel extends RadialMenu {
	/** Seconds after which letting go of the key uses the item. After a shorter press the wheel stays open. */
	private static final float HOLD = 0.25f;

	private float open;
	private boolean released;
	private final Signal.Listener<KeyEvent> letGo = this::key;

	/** What is looking for a slot, or null when the wheel is for using what is there. */
	private final Item putting;

	private ItemWheel(String[] names, Image[] icons, Item putting) {
		super(putting == null ? Messages.get(Toolbar.class, "quickslot_prompt") : name(putting), putting == null ? help() : "Pick a slot for\n" + name(putting), names, icons);
		this.putting = putting;
		KeyEvent.addKeyListener(letGo); // comes before the window's own, which takes every key
	}

	/** Opens it, or fires when the item from the last time is still being aimed. */
	static void open() {
		if (Dungeon.hero == null || !Dungeon.hero.isAlive()) return;
		if (QuickSlotButton.targetingSlot != -1 && QuickSlotButton.lastTarget != null) {
			GameKeys.tap(GameKeys.slot(QuickSlotButton.targetingSlot));
			return;
		}
		GameScene.cancel();
		show(null);
	}

	/** Opens it to pick a slot for this item. */
	static void put(Item item) { show(item); }

	boolean putting() { return putting != null; }

	private static void show(Item putting) {
		String[] names = new String[QuickSlot.SIZE];
		Image[] icons = new Image[QuickSlot.SIZE];
		for (int i = 0; i < names.length; i++) {
			Item item = usable(i);
			names[i] = item == null ? putting != null ? "Empty" : Messages.get(Toolbar.class, "quickslot_assign") : name(item);
			icons[i] = item == null ? new ItemSprite(ItemSpriteSheet.SOMETHING) : new ItemSprite(item);
		}
		Game.scene().addToFront(new ItemWheel(names, icons, putting));
	}

	/** What is in that quickslot and still there, or null. */
	static Item usable(int slot) {
		Item item = Dungeon.quickslot.getItem(slot);
		if (item == null || Dungeon.quickslot.isPlaceholder(slot)) return null;
		return Dungeon.hero.belongings.lostInventory() && !item.keptThroughLostInventory() ? null : item;
	}

	/** With how many there are, or the charges: there is no row of slots to read that from. */
	private static String name(Item item) {
		String charges = item.quantity() == 1 ? item.status() : null;
		return Messages.titleCase(item.title()) + (charges == null ? "" : " " + charges);
	}

	/** Which buttons do what. The row of buttons at the bottom left already says it for a controller. */
	private static String help() {
		if (ControllerHandler.controllerActive && PadSettings.glyphs()) return "";
		return line(SPDAction.LEFT_CLICK, "quickslot_select") + "\n" + line(SPDAction.RIGHT_CLICK, "quickslot_assign")
				+ "\n" + line(SPDAction.BACK, "quickslot_cancel");
	}

	private static String line(GameAction action, String does) {
		boolean pad = ControllerHandler.controllerActive;
		String button = pad || action == SPDAction.BACK ? KeyBindings.getKeyName(KeyBindings.getFirstKeyForAction(action, pad))
				: Messages.get(WndKeyBindings.class, action.name());
		return button + ": " + Messages.get(Toolbar.class, does);
	}

	@Override
	public synchronized void update() {
		super.update();
		open += Game.elapsed;
		if (!released) return;
		released = false;
		int at = ((WheelAccess) (Object) this).spdcoop$selected();
		if (at < 0) return;
		hide();
		onSelect(at, false);
	}

	/** Only takes note: using the item sends a key, and that cannot be done while keys are being read. */
	private boolean key(KeyEvent e) {
		if (e.pressed || KeyBindings.getActionForKey(e) != SPDAction.QUICKSLOT_SELECTOR) return false;
		KeyEvent.removeKeyListener(letGo);
		released = open > HOLD;
		return true;
	}

	/** Uses the item like the slot's own key does, and that waits until the hero is free. */
	@Override
	public void onSelect(int slot, boolean other) {
		if (putting != null) {
			QuickSlotButton.set(slot, putting);
			return;
		}
		if (!other && usable(slot) != null) {
			GameKeys.tap(GameKeys.slot(slot));
			return;
		}
		QuickSlots.choose(slot);
	}

	@Override
	public void destroy() {
		super.destroy();
		KeyEvent.removeKeyListener(letGo);
	}
}
