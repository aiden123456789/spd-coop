package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import spdcoop.api.AbilityChoice;
import spdcoop.api.AbilitySlot;
import spdcoop.api.ClassItem;
import spdcoop.api.SlotPick;
import spdcoop.api.SpellSlots;
import spdcoop.controller.logic.PadAction;

/** Puts items in the quickslots and takes them out again. */
final class QuickSlots {
	private QuickSlots() {}

	/** Whether this item could be in a quickslot at all. */
	static boolean fits(Item item) { return item != null && item.quantity() > 0 && item.defaultAction() != null; }

	/** Whether it is in a slot the player can see. */
	static boolean has(Item item) {
		if (item == null) return false;
		int slot = Dungeon.quickslot.getSlot(item);
		return slot >= 0 && slot < QuickSlotButton.lastVisible;
	}

	static void takeOut(Item item) {
		SpellSlots.forget(Dungeon.quickslot.getSlot(item));
		Dungeon.quickslot.clearItem(item);
		Item.updateQuickslot();
	}

	static void takeOut(int slot) {
		SpellSlots.forget(slot);
		Dungeon.quickslot.clearSlot(slot);
		Item.updateQuickslot();
	}

	/** The first empty one of those on the screen, or -1. */
	static int free() {
		for (int i = 0; i < QuickSlotButton.lastVisible; i++) if (Dungeon.quickslot.getItem(i) == null) return i;
		return -1;
	}

	/** Lets the player pick an item for this slot. */
	static void choose(int slot) { GameScene.selectItem(SlotPick.slot(slot)); }

	/** Lets the player pick what the ability button does. What is there already gives the button back its usual work. */
	static void chooseAbility() { choose(AbilityChoice.ABILITY, "The ability button", "does what it usually does again"); }

	/** The same for an extra ability. */
	static void choose(PadAction extra) { choose(extra.name(), extra.title, "has nothing on it any more"); }

	private static void choose(String button, String name, String without) {
		Hero h = Dungeon.hero;
		Item now = AbilityChoice.item(h, button);
		boolean made = AbilityChoice.made(h, button);
		GameScene.selectItem(new SlotPick() {
			@Override public String textPrompt() { return made ? "Pick one, or the same to reset" : "Pick one for this button"; }

			@Override
			public void onSelect(Item item) {
				if (item == null) return;
				// Her own weapon is what the button uses anyway, and then also the next one she takes in hand.
				boolean same = made && now != null && item.getClass() == now.getClass()
						|| button.equals(AbilityChoice.ABILITY) && h.heroClass == HeroClass.DUELIST && item == ClassItem.of(h);
				AbilityChoice.choose(h, button, same ? null : item);
				say(same, item.name());
			}

			@Override
			public void ability(AbilitySlot what) {
				boolean same = AbilityChoice.there(h, button, what);
				if (same) AbilityChoice.choose(h, button, null);
				else if (what.whole()) AbilityChoice.chooseOwn(h, button);
				else AbilityChoice.choosePart(h, button, what);
				say(same, what.name());
			}

			private void say(boolean same, String what) { GLog.i(same ? name + " " + without + "." : name + " now uses: " + what + "."); }
		});
	}
}
