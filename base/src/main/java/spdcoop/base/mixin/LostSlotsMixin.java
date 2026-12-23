package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A hero whose things are in a lost backpack can put none of them in a quickslot. The game then opens the
 * inventory with everything greyed out and does not say why, so this says it and leaves the inventory closed.
 */
@Mixin(GameScene.class)
abstract class LostSlotsMixin {
	@Inject(method = "selectItem", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$sayWhy(WndBag.ItemSelector what, CallbackInfoReturnable<WndBag> ci) {
		if (what == null || Dungeon.hero == null || !Dungeon.hero.belongings.lostInventory()) return;
		if (!Messages.get(QuickSlotButton.class, "select_item").equals(what.textPrompt())) return;
		for (Item i : Dungeon.hero.belongings) if (i != null && i.keptThroughLostInventory() && what.itemSelectable(i)) return;
		GameScene.cancel();
		GLog.w("Your things are in your backpack, where you fell. Pick it up to use them again.");
		ci.setReturnValue(null);
	}
}
