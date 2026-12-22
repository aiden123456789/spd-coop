package spdcoop.controller;

import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventoryPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndGame;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTabbed;
import com.watabou.input.ControllerHandler;
import com.watabou.input.GameAction;
import com.watabou.input.KeyBindings;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Scene;
import com.watabou.utils.PointF;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import spdcoop.api.AttackMode;
import spdcoop.api.HeroControl;
import spdcoop.api.HeroControls;
import spdcoop.controller.logic.HighlightNav;
import spdcoop.controller.logic.PadAction;
import spdcoop.controller.logic.PadReader;
import spdcoop.controller.logic.SlotWalk;
import spdcoop.controller.logic.StickMath;
import spdcoop.controller.mixin.ButtonAccess;
import spdcoop.controller.mixin.GameSceneAccess;
import spdcoop.controller.mixin.GroupAccess;
import spdcoop.controller.mixin.InventoryPaneAccess;
import spdcoop.controller.mixin.QuickSlotAccess;
import spdcoop.controller.mixin.WndTabbedAccess;

/**
 * What the controller's actions do, by what is on the screen.
 *
 * <p>In a window or menu, moving goes from button to button and Select presses the one in the frame. In
 * the dungeon Select presses whatever the cursor is on. The quickslot buttons put the cursor on a slot;
 * Select then uses it. An item that needs aiming can be aimed with the cursor or by going from enemy to
 * enemy, and a second Select on its slot fires at the enemy by itself.
 */
final class PadDriver {
	/** Runs when Select, or another button that can be held, comes up again. */
	private Runnable selectUp;
	private boolean clicking;
	private final List<PadAction> sent = new ArrayList<>();

	private int lastSlot = -1, slotBefore = -1;
	private boolean inWindow;
	private PointF paneBefore;
	/** The last thing done in the window was Back. */
	private boolean backed;
	/** The full-size inventory at the bottom has the controller. */
	private boolean inPane;
	private Scene scene;

	/** Lets go of everything. */
	void rest() {
		ControllerHandler.leftStickPosition.set(0, 0);
		ControllerHandler.rightStickPosition.set(0, 0);
	}

	void frame(PadReader pad) {
		Scene s = Game.scene();
		if (s == null) return;
		if (s != scene) { // whatever was held belongs to the scene that is gone
			scene = s;
			selectUp = null;
			clicking = false;
			sent.clear();
			inPane = inWindow = false;
			slotBefore = -1;
		}
		releaseHeld(pad);
		if (KeyBindings.bindingKey) { // the game is waiting for a key of its own
			rest();
			return;
		}
		boolean dungeon = s instanceof GameScene && Dungeon.hero != null && Dungeon.level != null;
		Window window = topWindow(s);
		windows(window != null, dungeon);
		cursor(pad, dungeon && window == null);
		if (window != null) window(pad, window);
		else if (dungeon) dungeon(pad);
		else menu(pad);
	}

	/** A window gets the frame, not the cursor. Afterwards the cursor is back on the quickslot it was on. */
	private void windows(boolean open, boolean dungeon) {
		if (open == inWindow) return;
		inWindow = open;
		if (open) {
			slotBefore = dungeon ? slotUnder() : -1;
			paneBefore = inPane ? ControllerHandler.getControllerPointerPos() : null;
			backed = false;
			if (!clicking) PadCursor.hide();
		} else {
			QuickSlotButton b = dungeon && slotBefore >= 0 ? QuickSlotAccess.spdcoop$slots()[slotBefore] : null;
			if (b != null && b.isVisible()) PadCursor.to(b);
			if (dungeon && paneBefore != null && backed) { // only looked at an item: back to the inventory
				inPane = true;
				PadCursor.to(paneBefore);
			}
			slotBefore = -1;
			paneBefore = null;
		}
	}

	private void releaseHeld(PadReader pad) {
		if (selectUp != null && !pad.held(PadAction.SELECT)) {
			selectUp.run();
			selectUp = null;
		}
		for (PadAction a : new ArrayList<>(sent)) {
			if (pad.held(a)) continue;
			GameKeys.send(gameAction(a), false);
			sent.remove(a);
		}
	}

	// ---- the cursor

	private void cursor(PadReader pad, boolean dungeon) {
		float x = pad.axis(PadAction.CURSOR_LEFT, PadAction.CURSOR_RIGHT), y = pad.axis(PadAction.CURSOR_UP, PadAction.CURSOR_DOWN);
		float far = StickMath.magnitude(x, y, PadSettings.deadZone()), length = (float) Math.sqrt(x * x + y * y);
		if (far <= 0) {
			ControllerHandler.rightStickPosition.set(0, 0);
			return;
		}
		if (dungeon && aiming() && (slotUnder() >= 0 || !PadCursor.shown())) PadCursor.to(aimAt()); // start where the shot would go
		else if (dungeon && !PadCursor.shown() && !inPane) PadCursor.toHero();
		else if (!PadCursor.shown()) PadCursor.to((Char) null);
		MenuNav.hideFrame();
		// The game ignores anything under 0.2.
		float speed = 0.3f + 0.7f * far;
		ControllerHandler.rightStickPosition.set(x / length * speed, y / length * speed);
	}

	private void clickUnderCursor() {
		PadCursor.click(true);
		clicking = true;
		selectUp = () -> {
			PadCursor.click(false);
			clicking = false;
		};
	}

	// ---- menus and windows

	private void menu(PadReader pad) {
		MenuNav.attach();
		still();
		steps(pad);
		if (pad.pressed(PadAction.SELECT)) selectInMenu();
		if (pad.pressed(PadAction.BACK)) GameKeys.tap(SPDAction.BACK);
	}

	private void window(PadReader pad, Window w) {
		still();
		inPane = false;
		if (ControllerHandler.controllerActive && !PadCursor.shown()) WindowNav.focus(w);
		steps(pad);
		int tab = pressed(pad, PadAction.BAG_LEFT, PadAction.BAG_RIGHT);
		if (tab == 0) tab = pressed(pad, PadAction.SLOT_LEFT, PadAction.SLOT_RIGHT);
		if (tab != 0 && w instanceof WndTabbed) {
			changeTab((WndTabbed) w, tab);
			return;
		}
		if (pad.pressed(PadAction.SELECT)) {
			backed = false;
			selectInMenu();
		} else if (pad.pressed(PadAction.BACK) || pad.pressed(PadAction.PAUSE)) {
			backed = true;
			GameKeys.tap(SPDAction.BACK);
		}
		if (pad.pressed(PadAction.INVENTORY)) GameKeys.tap(SPDAction.INVENTORY); // closes the bag again
	}

	private static void steps(PadReader pad) {
		int dx = pad.step(PadAction.MOVE_LEFT, PadAction.MOVE_RIGHT), dy = pad.step(PadAction.MOVE_UP, PadAction.MOVE_DOWN);
		if (dx == 0 && dy == 0) return;
		PadCursor.hide();
		if (dy != 0) GameKeys.tapCode(dy > 0 ? WindowNav.DOWN : WindowNav.UP);
		else GameKeys.tapCode(dx > 0 ? WindowNav.RIGHT : WindowNav.LEFT);
	}

	private void selectInMenu() {
		if (PadCursor.shown()) clickUnderCursor();
		else GameKeys.tapCode(Input.Keys.BUTTON_A);
	}

	/** The next bag, or the next tab of any other window that has them. */
	private static void changeTab(WndTabbed w, int dir) {
		List<?> tabs = ((WndTabbedAccess) w).spdcoop$tabs();
		if (tabs.size() < 2) return;
		int at = tabs.indexOf(selected(w));
		((ButtonAccess) tabs.get(Math.floorMod(Math.max(0, at) + dir, tabs.size()))).spdcoop$click();
	}

	/** The type of a tab is hidden, so an accessor cannot name it. */
	private static Object selected(WndTabbed w) {
		try {
			Field f = WndTabbed.class.getDeclaredField("selected");
			f.setAccessible(true);
			return f.get(w);
		} catch (ReflectiveOperationException e) {
			return null; // starts from the first tab
		}
	}

	// ---- the dungeon

	private void dungeon(PadReader pad) {
		InventoryPane pane = InventoryPaneAccess.spdcoop$instance();
		if (pane == null || !pane.isVisible()) inPane = false;
		else if (pane.isSelecting() && !inPane) enterPane(pane); // it waits for an item
		if (inPane) {
			still();
			if (pane(pad, pane)) return;
		} else {
			walk(pad);
		}

		int slots = pressed(pad, PadAction.SLOT_LEFT, PadAction.SLOT_RIGHT);
		if (slots != 0) toSlot(slots);
		if (pad.pressed(PadAction.INVENTORY)) inventory(pane);
		if (pad.pressed(PadAction.PAUSE)) GameScene.show(new WndGame());
		else if (pad.pressed(PadAction.BACK)) back();
		else if (pad.pressed(PadAction.SELECT)) select();
		if (inPane) return;

		int foe = pressed(pad, PadAction.TARGET_LEFT, PadAction.TARGET_RIGHT);
		if (foe != 0) {
			boolean aiming = aiming();
			Char c = Foes.next(foe);
			if (c != null && aiming) PadCursor.to(c); // Select fires there
		}
		for (PadAction a : new PadAction[] {PadAction.ATTACK, PadAction.WAIT, PadAction.EXAMINE, PadAction.ABILITY, PadAction.JOURNAL, PadAction.ZOOM_IN, PadAction.ZOOM_OUT})
			if (pad.pressed(a)) hold(a);
		if (pad.pressed(PadAction.EXAMINE)) PadCursor.to(aimAt()); // it asks for a place to look at
		HeroControl control = HeroControls.get();
		if (pad.pressed(PadAction.MODE) && control != null && control.realTime())
			control.attackMode(control.attackMode() == AttackMode.AUTO ? AttackMode.MANUAL : AttackMode.AUTO);
	}

	/** The key goes down now and comes up when the button does, so that holding works too. */
	private void hold(PadAction a) {
		GameKeys.send(gameAction(a), true);
		if (!sent.contains(a)) sent.add(a);
	}

	private static GameAction gameAction(PadAction a) {
		return switch (a) {
			case ATTACK -> SPDAction.TAG_ATTACK;
			case WAIT -> SPDAction.WAIT_OR_PICKUP;
			case EXAMINE -> SPDAction.EXAMINE;
			case ABILITY -> SPDAction.TAG_ACTION;
			case JOURNAL -> SPDAction.JOURNAL;
			case ZOOM_IN -> SPDAction.ZOOM_IN;
			case ZOOM_OUT -> SPDAction.ZOOM_OUT;
			default -> throw new IllegalArgumentException(a.name());
		};
	}

	private void walk(PadReader pad) {
		float x = pad.axis(PadAction.MOVE_LEFT, PadAction.MOVE_RIGHT), y = pad.axis(PadAction.MOVE_UP, PadAction.MOVE_DOWN);
		ControllerHandler.leftStickPosition.set(x, y);
		// The hero walks off: a cursor left behind in the dungeon means nothing. One on a quickslot stays.
		if (StickMath.magnitude(x, y, PadSettings.deadZone()) > 0 && PadCursor.shown() && slotUnder() < 0
				&& ControllerHandler.rightStickPosition.isZero()) PadCursor.hide();
	}

	private static void still() { ControllerHandler.leftStickPosition.set(0, 0); }

	private void select() {
		int slot = slotUnder();
		if (aiming() && (slot >= 0 || !PadCursor.shown())) {
			fire(slot);
		} else if (slot >= 0) {
			// The first enemy to aim at, so that the next press can fire.
			Char c = Foes.best();
			if (c != null) QuickSlotButton.target(c);
			lastSlot = slot;
			GameAction key = GameKeys.slot(slot);
			GameKeys.send(key, true);
			selectUp = () -> GameKeys.send(key, false);
		} else if (PadCursor.shown()) {
			clickUnderCursor();
		} else if (!Dungeon.hero.isAlive()) {
			PadCursor.to((Char) null); // to reach the buttons that are there now
		} else if (Foes.best() != null) {
			Char c = Foes.best();
			if (Dungeon.hero.canAttack(c)) {
				GameKeys.send(SPDAction.TAG_ATTACK, true);
				selectUp = () -> GameKeys.send(SPDAction.TAG_ATTACK, false);
			} else {
				GameScene.handleCell(c.pos); // walk up to it, as a click would
			}
		} else {
			GameScene.handleCell(Dungeon.hero.pos); // pick up, use the stairs, or trample the grass
		}
	}

	/** Fires what is being aimed without aiming any further. With nobody to hit it is put away again. */
	private static void fire(int slot) {
		Char c = Foes.best();
		if (c == null) {
			GameScene.cancel();
			return;
		}
		Item item = slot >= 0 ? Dungeon.quickslot.getItem(slot) : null;
		int cell = item == null ? QuickSlotButton.autoAim(c) : QuickSlotButton.autoAim(c, item);
		GameScene.handleCell(cell >= 0 ? cell : c.pos);
	}

	private void back() {
		if (aiming()) {
			GameScene.cancel();
		} else if (inPane) {
			leavePane();
		} else if (PadCursor.shown()) {
			PadCursor.hide();
		} else if (Dungeon.hero.curAction != null || Dungeon.hero.resting) {
			GameScene.cancel();
		}
	}

	/** An item or ability waits for a cell (the usual listener asks for nothing). */
	private static boolean aiming() {
		CellSelector s = GameSceneAccess.spdcoop$cellSelector();
		return s != null && s.listener != null && s.listener.prompt() != null;
	}

	private static Char aimAt() {
		Char c = Foes.best();
		return c != null ? c : Dungeon.hero;
	}

	// ---- quickslots

	private static int slotUnder() {
		QuickSlotButton[] slots = QuickSlotAccess.spdcoop$slots();
		for (int i = 0; i < slots.length; i++) if (PadCursor.over(slots[i])) return i;
		return -1;
	}

	private void toSlot(int dir) {
		QuickSlotButton[] slots = QuickSlotAccess.spdcoop$slots();
		boolean[] shown = new boolean[slots.length];
		for (int i = 0; i < slots.length; i++) shown[i] = slots[i] != null && slots[i].isVisible() && slots[i].width() > 0;
		int to = SlotWalk.next(shown, inPane ? -1 : slotUnder(), lastSlot, dir);
		if (to < 0) return;
		if (aiming()) GameScene.cancel(); // another item is wanted
		inPane = false;
		lastSlot = to;
		PadCursor.to(slots[to]);
	}

	// ---- the inventory

	private void inventory(InventoryPane pane) {
		if (SPDSettings.interfaceSize() < 2 || pane == null) {
			GameKeys.tap(SPDAction.INVENTORY); // the bag is a window
		} else if (inPane) {
			leavePane();
		} else {
			if (!pane.visible) GameScene.toggleInvPane();
			if (aiming()) GameScene.cancel();
			enterPane(pane);
		}
	}

	private void enterPane(InventoryPane pane) {
		inPane = true;
		List<Button> all = WindowNav.buttonsIn(pane);
		if (!all.isEmpty()) PadCursor.to(all.get(HighlightNav.nearestTopLeft(WindowNav.boxes(all))));
	}

	private void leavePane() {
		inPane = false;
		PadCursor.hide();
	}

	/** In the inventory at the bottom of the screen the cursor goes from slot to slot. True if that was all. */
	private boolean pane(PadReader pad, InventoryPane pane) {
		int bag = pressed(pad, PadAction.BAG_LEFT, PadAction.BAG_RIGHT);
		if (bag != 0) {
			changeBag(pane, bag);
			return true;
		}
		if (pane.isSelecting() && pad.pressed(PadAction.BACK)) {
			GameKeys.tap(SPDAction.BACK); // picks nothing
			leavePane();
			return true;
		}
		int dx = pad.step(PadAction.MOVE_LEFT, PadAction.MOVE_RIGHT), dy = pad.step(PadAction.MOVE_UP, PadAction.MOVE_DOWN);
		List<Button> all = WindowNav.buttonsIn(pane);
		if (all.isEmpty()) return false;
		int at = -1;
		for (int i = 0; i < all.size(); i++) if (PadCursor.over(all.get(i))) at = i;
		if (at < 0 && (!PadCursor.shown() || dx != 0 || dy != 0)) {
			PadCursor.to(all.get(HighlightNav.nearestTopLeft(WindowNav.boxes(all))));
			return false;
		}
		if (dx == 0 && dy == 0) return false;
		int to = HighlightNav.next(WindowNav.boxes(all), at, dy != 0 ? 0 : dx, dy);
		if (to >= 0) PadCursor.to(all.get(to));
		return false;
	}

	private static void changeBag(InventoryPane pane, int dir) {
		List<Button> bags = new ArrayList<>();
		for (Object b : ((InventoryPaneAccess) pane).spdcoop$bags()) if (((Button) b).visible) bags.add((Button) b);
		int count = bags.size(), at = Dungeon.hero.belongings.getBags().indexOf(InventoryPane.lastBag);
		if (count >= 2) ((ButtonAccess) bags.get(Math.floorMod(Math.max(0, at) + dir, count))).spdcoop$click();
	}

	// ---- helpers

	private static int pressed(PadReader pad, PadAction less, PadAction more) {
		return (pad.pressed(more) ? 1 : 0) - (pad.pressed(less) ? 1 : 0);
	}

	private static Window topWindow(Scene s) {
		ArrayList<Gizmo> members = ((GroupAccess) s).spdcoop$members();
		for (int i = members.size() - 1; i >= 0; i--) if (members.get(i) instanceof Window w) return w;
		return null;
	}
}
