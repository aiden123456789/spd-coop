package spdcoop.shopkeeper;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ImpShopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import spdcoop.shopkeeper.mixin.WindowAccess;

/** Turns a peaceful shopkeeper into one that fights. */
public final class Provoke {
	private static final int GAP = 2;
	private static final int ROW = 18;

	private Provoke() {}

	/**
	 * Swaps the shopkeeper for his fighting form. His own destroy() is not called, because that
	 * is what takes the goods away.
	 */
	public static AngryShopkeeper start(Shopkeeper keeper) {
		if (Dungeon.level == null || !ready(keeper) || !Dungeon.level.mobs.remove(keeper)) return null;
		Actor.remove(keeper);
		if (keeper.sprite != null) keeper.sprite.killAndErase();

		AngryShopkeeper angry = new AngryShopkeeper(Dungeon.depth, keeper instanceof ImpShopkeeper);
		angry.pos = keeper.pos;
		angry.stock.addAll(keeper.buybackItems);
		GameScene.add(angry);
		angry.confront(Dungeon.hero);
		return angry;
	}

	private static boolean ready(Shopkeeper keeper) { return ((GuardOwner) keeper).spdcoop$guard().ready(); }

	private static void busy() { GLog.w("The shopkeeper is busy with a monster. He will only fight you once he is back in his spot."); }

	/** Adds "Attack" under the menu's own rows. */
	public static Window addButton(Window menu, Shopkeeper keeper) {
		int width = ((WindowAccess) menu).spdcoop$width(), height = ((WindowAccess) menu).spdcoop$height();
		RedButton attack = new RedButton("Attack") {
			@Override
			protected void onClick() {
				menu.hide();
				if (ready(keeper)) confirm(keeper);
				else busy();
			}
		};
		menu.add(attack);
		attack.setRect(0, height + GAP, width, ROW);
		menu.resize(width, height + GAP + ROW);
		return menu;
	}

	private static void confirm(Shopkeeper keeper) {
		GameScene.show(new WndOptions(keeper.sprite(), Messages.titleCase(keeper.name()),
				"He is as strong as the toughest creatures around here, all at once. If you win, everything in the shop is yours. If you attack, there is no taking it back.",
				"Attack him", "Never mind") {
			@Override
			protected void onSelect(int index) {
				if (index == 0 && start(keeper) == null) busy();
			}
		});
	}
}
