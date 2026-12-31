package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.api.KitSlot;
import spdcoop.realtime.Lock;

/** A spell or ability in a quickslot is in no bag, and can be used all the same. The slot that aims at a friend gives it at the second press, as with an enemy. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton$1")
abstract class SlotPressMixin extends ItemSlot {
	@Inject(method = "onClick", at = @At("HEAD"), cancellable = true)
	private void spdcoop$give(CallbackInfo ci) { if (Lock.begun(item) && Lock.give()) ci.cancel(); }

	@Redirect(method = "onClick", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Belongings;contains(Lcom/shatteredpixel/shatteredpixeldungeon/items/Item;)Z"))
	private boolean spdcoop$there(Belongings all, Item used) {
		Lock.begin(used);
		return used instanceof KitSlot || all.contains(used);
	}
}
