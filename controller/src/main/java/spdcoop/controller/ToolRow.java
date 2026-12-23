package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import spdcoop.controller.mixin.GameToolbarAccess;
import spdcoop.controller.mixin.QuickSlotAccess;

/** The buttons along the bottom of the dungeon, from left to right: search, wait, quickslots or their wheel, and inventory. */
final class ToolRow {
	enum Kind { SEARCH, WAIT, INVENTORY, SLOT, WHEEL }

	/** @param slot the number of a quickslot, or -1 */
	record Tool(Kind kind, int slot, Component button) {
		boolean quick() { return kind == Kind.SLOT || kind == Kind.WHEEL; }
	}

	private ToolRow() {}

	static List<Tool> shown() {
		List<Tool> out = new ArrayList<>();
		QuickSlotButton[] slots = QuickSlotAccess.spdcoop$slots();
		for (int i = 0; i < slots.length; i++) add(out, Kind.SLOT, i, slots[i]);
		add(out, Kind.WHEEL, -1, WheelTile.shown());
		Toolbar bar = Game.scene() instanceof GameToolbarAccess g ? g.spdcoop$toolbar() : null;
		if (bar != null) {
			add(out, Kind.SEARCH, -1, field(bar, "btnSearch"));
			add(out, Kind.WAIT, -1, field(bar, "btnWait"));
			add(out, Kind.INVENTORY, -1, field(bar, "btnInventory"));
		}
		// Row by row, then left to right along each row, so the two rows walk in order.
		float base = bar != null ? bar.top() : 0;
		out.sort(Comparator.comparingDouble((Tool t) -> Math.round((t.button.top() - base) / 12f))
				.thenComparingDouble(t -> t.button.left()));
		return out;
	}

	/** What L1 and R1 go along: the quickslots, or the button of their wheel. The other buttons have buttons of their own. */
	static List<Tool> quick() {
		List<Tool> out = shown();
		out.removeIf(t -> !t.quick());
		return out;
	}

	private static void add(List<Tool> out, Kind kind, int slot, Component b) {
		if (b != null && b.isVisible() && b.width() > 0 && b.top() < PixelScene.uiCamera.height) out.add(new Tool(kind, slot, b));
	}

	/** The type of these buttons is hidden, so an accessor cannot name it. */
	static Component field(Toolbar bar, String name) {
		try {
			Field f = Toolbar.class.getDeclaredField(name);
			f.setAccessible(true);
			return (Button) f.get(bar);
		} catch (ReflectiveOperationException e) {
			return null;
		}
	}

	/** What the cursor is on, or null. */
	static Tool under() {
		if (!PadCursor.shown()) return null;
		for (Tool t : shown()) if (PadCursor.over(t.button)) return t;
		return null;
	}
}
