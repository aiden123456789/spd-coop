package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import spdcoop.api.AbilityChoice;
import spdcoop.api.ClassItem;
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
	static void choose(int slot) {
		GameScene.selectItem(new WndBag.ItemSelector() {
			@Override public String textPrompt() { return Messages.get(QuickSlotButton.class, "select_item"); }
			@Override public boolean itemSelectable(Item item) { return item.defaultAction() != null; }
			@Override public void onSelect(Item item) { if (item != null) QuickSlotButton.set(slot, item); }
		});
	}

	/** Lets the player pick an item for the ability button. The one that is there already gives the button back its usual work. */
	static void chooseAbility(Runnable own) { choose(AbilityChoice.ABILITY, "The ability button", "does what it usually does again", own); }

	/** The same for an extra ability. */
	static void choose(PadAction extra, Runnable own) { choose(extra.name(), extra.title, "has nothing on it any more", own); }

	/** The subclasses that have an ability to press a button for. */
	private static final Set<HeroSubClass> ABLE = EnumSet.of(HeroSubClass.BERSERKER, HeroSubClass.GLADIATOR, HeroSubClass.ASSASSIN, HeroSubClass.FREERUNNER,
			HeroSubClass.SNIPER, HeroSubClass.CHAMPION, HeroSubClass.MONK);

	/** Whoever has an ability of their subclass can put that on a button as well as any item. {@code own} uses it now. */
	private static void choose(String button, String name, String without, Runnable own) {
		Hero h = Dungeon.hero;
		if (h.subClass == null || !ABLE.contains(h.subClass)) {
			choose(button, name, without);
			return;
		}
		String title = Messages.titleCase(h.subClass.title()) + " Ability";
		boolean there = AbilityChoice.own(h, button);
		List<String> words = new ArrayList<>(List.of(there ? title + " (here now)" : title, "An Item Or Weapon"));
		List<Runnable> does = new ArrayList<>(List.of(() -> {
			if (there) return;
			AbilityChoice.chooseOwn(h, button);
			GLog.i(name + " now uses the " + title + ".");
		}, () -> choose(button, name, without)));
		if (AbilityChoice.made(h, button)) {
			words.add(button.equals(AbilityChoice.ABILITY) ? "As It Was At First" : "Nothing");
			does.add(() -> {
				AbilityChoice.choose(h, button, null);
				GLog.i(name + " " + without + ".");
			});
		}
		// Her weapon has the button to begin with, and without this there would be no other for the ability of her subclass.
		if (h.heroClass == HeroClass.DUELIST && ActionIndicator.action != null) {
			words.add("Use The " + title + " Now");
			does.add(own);
		}
		GameScene.show(new WndOptions(name, "What should this button do?", words.toArray(new String[0])) {
			@Override protected void onSelect(int i) { does.get(i).run(); }
		});
	}

	private static void choose(String button, String name, String without) {
		Item now = AbilityChoice.item(Dungeon.hero, button);
		boolean made = AbilityChoice.made(Dungeon.hero, button);
		GameScene.selectItem(new WndBag.ItemSelector() {
			@Override public String textPrompt() { return now != null ? "Pick an item, or the same to reset" : "Pick an item for this button"; }
			@Override public boolean itemSelectable(Item item) { return item.defaultAction() != null; }
			@Override public void onSelect(Item item) {
				if (item == null) return;
				// Her own weapon is what the button uses anyway, and then also the next one she takes in hand.
				boolean same = made && now != null && item.getClass() == now.getClass()
						|| button.equals(AbilityChoice.ABILITY) && Dungeon.hero.heroClass == HeroClass.DUELIST && item == ClassItem.of(Dungeon.hero);
				AbilityChoice.choose(Dungeon.hero, button, same ? null : item);
				GLog.i(same ? name + " " + without + "." : name + " now uses: " + item.name() + ".");
			}
		});
	}
}
