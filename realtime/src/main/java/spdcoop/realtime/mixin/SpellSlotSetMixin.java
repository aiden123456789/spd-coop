package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.api.SpellSlots;
import spdcoop.realtime.ui.WndSpellSlot;

/** Whoever puts the holy tome into a quickslot is asked for which of its spells. */
@Mixin(QuickSlotButton.class)
abstract class SpellSlotSetMixin {
	@Inject(method = "set(ILcom/shatteredpixel/shatteredpixeldungeon/items/Item;)V", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$which(int slot, Item item, CallbackInfo ci) {
		if (item instanceof HolyTome && !WndSpellSlot.whole && SpellSlots.reads(Dungeon.hero)) {
			SpellSlots.pages.show(slot, item);
			ci.cancel();
			return;
		}
		SpellSlots.forget(slot);
	}
}
