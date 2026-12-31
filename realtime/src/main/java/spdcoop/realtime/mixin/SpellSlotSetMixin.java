package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Shadow;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.api.AbilitySlot;
import spdcoop.api.SpellSlots;
import spdcoop.realtime.ui.WndSpellSlot;

/** Whoever puts the holy tome into a quickslot is asked for which of its spells, and whoever fills one whether an ability goes there. */
@Mixin(QuickSlotButton.class)
abstract class SpellSlotSetMixin {
	@Shadow private int slotNum;

	/** Whoever has abilities can put those there too. */
	@WrapOperation(method = "onClick", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectItem(Lcom/shatteredpixel/shatteredpixeldungeon/windows/WndBag$ItemSelector;)Lcom/shatteredpixel/shatteredpixeldungeon/windows/WndBag;"))
	private WndBag spdcoop$item(WndBag.ItemSelector all, Operation<WndBag> rules) {
		SpellSlots.pick(slotNum, () -> rules.call(all));
		return null;
	}

	@Inject(method = "set(ILcom/shatteredpixel/shatteredpixeldungeon/items/Item;)V", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$which(int slot, Item item, CallbackInfo ci) {
		if (item instanceof HolyTome && !WndSpellSlot.whole && SpellSlots.reads(Dungeon.hero)) {
			SpellSlots.pages.show(slot, item);
			ci.cancel();
			return;
		}
		AbilitySlot hers = AbilitySlot.of(Dungeon.hero, item); // the weapon in her hand stands for any that she will hold there
		if (hers != null) {
			SpellSlots.put(slot, hers);
			ci.cancel();
			return;
		}
		SpellSlots.forget(slot);
	}
}
