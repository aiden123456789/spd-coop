package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import java.util.ArrayList;
import java.util.List;
import spdcoop.api.AbilitySlot;
import spdcoop.api.KitSlot;
import spdcoop.api.SpellSlots;

/** Puts abilities into quickslots. */
public final class WndAbilitySlot {
	private WndAbilitySlot() {}

	/** What goes into this slot: an ability, or an item, which {@code item} has picked. */
	public static void what(int slot, Runnable item) {
		List<AbilitySlot> all = AbilitySlot.all(Dungeon.hero);
		List<String> words = new ArrayList<>(List.of("An Item"));
		for (AbilitySlot a : all) words.add(a.name());
		GameScene.show(new WndOptions("Quickslot " + (slot + 1), "What should go there?", words.toArray(new String[0])) {
			@Override
			protected void onSelect(int i) {
				if (i == 0) item.run();
				else SpellSlots.put(slot, (KitSlot) all.get(i - 1));
			}
		});
	}

	/** Which of them goes into a slot, and then which slot. */
	public static void which() {
		List<AbilitySlot> all = AbilitySlot.all(Dungeon.hero);
		GameScene.show(new WndOptions("Quickslots", "Which one do you want in a quickslot?", all.stream().map(Item::name).toArray(String[]::new)) {
			@Override protected void onSelect(int i) { where(all.get(i)); }
		});
	}

	private static void where(AbilitySlot what) {
		String[] slots = new String[QuickSlotButton.lastVisible];
		for (int i = 0; i < slots.length; i++) {
			Item there = Dungeon.quickslot.getItem(i);
			slots[i] = (i + 1) + ": " + (there == null ? "Empty" : Messages.titleCase(there.name()));
		}
		GameScene.show(new WndOptions(what.name(), "Into which quickslot?", slots) {
			@Override protected void onSelect(int i) { SpellSlots.put(i, (KitSlot) what); }
		});
	}
}
