package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import java.util.List;

/**
 * Picks what goes on a button or into a quickslot, from the bag as for any item. The ability of the hero's subclass is in no bag, so
 * its button stands beside it, and can be picked there. One that has several to choose from opens the game's list of them.
 */
public abstract class SlotPick extends WndBag.ItemSelector {
	/** Shows what an ability has to choose from. Set by the mod that has the window. */
	public interface Menu { void show(SlotPick pick, List<AbilitySlot> parts); }
	public static Menu menu;
	/** The button of the ability while it can be picked beside the inventory at the bottom of the screen, or else null. */
	public static Button tag;

	@Override public boolean itemSelectable(Item item) { return item.defaultAction() != null; }

	/** An ability was picked, or one part of it. */
	public abstract void ability(AbilitySlot what);

	/** The button beside the bag was pressed, and the bag is closed. */
	public final void beside() {
		AbilitySlot own = AbilitySlot.own(Dungeon.hero);
		if (own == null) return;
		List<AbilitySlot> parts = AbilitySlot.parts(Dungeon.hero);
		if (parts.isEmpty() || menu == null) ability(own);
		else menu.show(this, parts);
	}

	/** For a quickslot. */
	public static SlotPick slot(int n) {
		return new SlotPick() {
			@Override public String textPrompt() { return Messages.get(QuickSlotButton.class, "select_item"); }
			@Override public void onSelect(Item item) { if (item != null) QuickSlotButton.set(n, item); }
			@Override public void ability(AbilitySlot what) { SpellSlots.put(n, (KitSlot) what); }
		};
	}
}
