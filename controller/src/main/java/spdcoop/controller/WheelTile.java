package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndKeyBindings;
import com.watabou.input.GameAction;
import com.watabou.input.KeyBindings;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PointF;
import com.watabou.utils.Signal;
import spdcoop.controller.mixin.QuickSlotAccess;

/**
 * Takes the place of the quickslots on the toolbar when the player wants the wheel: one button with every
 * quickslot item in a small ring. The slots stay, out of sight, so that their keys and aiming go on working.
 */
public final class WheelTile extends Button {
	private static final float WIDTH = 22, HEIGHT = 24, RING = 7, SCALE = 0.4f;
	/** The same for a ring of more than six. */
	private static final float WIDE_RING = 9, WIDE_SCALE = 0.25f;
	private static final float FAINT = 0.3f;
	/** How many places the ring has: six as in the game, or all when a slot beyond those is filled. */
	private int places = 6;
	/** The one on the toolbar now, or null. */
	private static WheelTile shown;

	private Image back;
	/** The key was pressed. The wheel opens with the next frame, not while keys are being read. */
	private boolean asked;
	private final Item[] items = new Item[QuickSlot.SIZE];
	/** Which of them cannot be used now. They are faint, as in the row of slots. */
	private final boolean[] faint = new boolean[QuickSlot.SIZE];
	private final Image[] icons = new Image[QuickSlot.SIZE];
	private final Signal.Listener<KeyEvent> keys = this::key;

	public WheelTile() {
		shown = this;
		KeyEvent.addKeyListener(keys); // before the original's hidden button for the same key
	}

	static WheelTile shown() { return shown != null && shown.isVisible() ? shown : null; }

	@Override
	protected void createChildren() {
		super.createChildren();
		back = new Image(Assets.Interfaces.TOOLBAR, 64, 0, (int) WIDTH, (int) HEIGHT);
		add(back);
	}

	/** After the toolbar has put its own buttons in their places. */
	public void place(Toolbar bar) {
		boolean on = PadSettings.wheel();
		visible = active = on;
		if (!on) {
			killTooltip();
			return;
		}
		boolean ready = Dungeon.hero != null && Dungeon.hero.ready && Dungeon.hero.isAlive();
		for (QuickSlotButton slot : QuickSlotAccess.spdcoop$slots()) {
			if (slot == null || !(slot.parent instanceof Component tool)) continue;
			tool.visible = true;
			tool.setPos(tool.left(), PixelScene.uiCamera.height + 1);
			slot.enable(ready);
		}
		QuickSlotButton.lastVisible = QuickSlot.SIZE;
		Component swap = ToolRow.field(bar, "btnSwap"), bag = ToolRow.field(bar, "btnInventory"),
				search = ToolRow.field(bar, "btnSearch"), wait = ToolRow.field(bar, "btnWait");
		swap.visible = swap.active = false;
		swap.setPos(0, PixelScene.uiCamera.height + 1);
		if (SPDSettings.interfaceSize() > 0) {
			setRect(search.left() - WIDTH, search.top() + 2, WIDTH, HEIGHT);
			return;
		}
		boolean flip = SPDSettings.flipToolbar();
		if (Toolbar.Mode.CENTER.name().equals(SPDSettings.toolbarMode())) {
			// The original centred the row with its slots.
			float left = Math.min(bag.left(), wait.left()), right = Math.max(bag.right(), wait.right());
			float by = PixelScene.align((bar.width() + (flip ? -WIDTH : WIDTH) - left - right) / 2);
			for (Component c : new Component[] {bag, search, wait}) c.setPos(c.left() + by, c.top());
		}
		setRect(flip ? bag.right() : bag.left() - WIDTH, bag.top() + 2, WIDTH, HEIGHT);
	}

	@Override
	protected void layout() {
		super.layout();
		back.x = x;
		back.y = y;
		for (int i = 0; i < icons.length; i++) if (icons[i] != null) put(i);
	}

	private void put(int i) {
		icons[i].scale.set(PixelScene.align(places > 6 ? WIDE_SCALE : SCALE));
		PointF at = new PointF().polar(PointF.PI2 / places * i - PointF.PI / 2, places > 6 ? WIDE_RING : RING);
		icons[i].x = x + WIDTH / 2 + at.x - icons[i].width() / 2;
		icons[i].y = y + HEIGHT / 2 + at.y - icons[i].height() / 2;
		PixelScene.align(icons[i]);
	}

	@Override
	public void update() {
		super.update();
		if (!visible || Dungeon.hero == null) return;
		if (asked) {
			asked = false;
			ItemWheel.open();
		}
		int want = 6;
		for (int i = 6; i < icons.length; i++) if (Dungeon.quickslot.getItem(i) != null) want = icons.length;
		if (want != places) {
			places = want;
			layout();
		}
		for (int i = 0; i < icons.length; i++) {
			Item item = Dungeon.quickslot.getItem(i);
			boolean no = item != null && ItemWheel.usable(i) == null;
			if (item == items[i] && no == faint[i] && (item == null || icons[i] != null)) continue;
			items[i] = item;
			faint[i] = no;
			if (icons[i] != null) icons[i].killAndErase();
			icons[i] = null;
			if (item == null) continue;
			icons[i] = new ItemSprite(item);
			icons[i].alpha(no ? FAINT : 1);
			add(icons[i]);
			put(i);
		}
	}

	public void alpha(float value) {
		back.alpha(value);
		for (int i = 0; i < icons.length; i++) if (icons[i] != null) icons[i].alpha(faint[i] ? value * FAINT : value);
	}

	private boolean key(KeyEvent e) {
		if (!visible || !e.pressed || KeyBindings.getActionForKey(e) != SPDAction.QUICKSLOT_SELECTOR) return false;
		asked = true;
		return true;
	}

	@Override
	protected void onPointerDown() {
		back.brightness(1.4f);
		Sample.INSTANCE.play(Assets.Sounds.CLICK);
	}

	@Override protected void onPointerUp() { back.resetColor(); }
	@Override protected void onClick() { ItemWheel.open(); }

	@Override public GameAction secondaryTooltipAction() { return SPDAction.QUICKSLOT_SELECTOR; }
	@Override protected String hoverText() { return Messages.titleCase(Messages.get(WndKeyBindings.class, "quickslot_selector")); }

	@Override
	public synchronized void destroy() {
		super.destroy();
		KeyEvent.removeKeyListener(keys);
		if (shown == this) shown = null;
	}
}
