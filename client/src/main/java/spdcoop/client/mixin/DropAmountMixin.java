package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.client.NetGame;
import spdcoop.dropamount.DropAmount;

/** The amount window asks the host to drop that many. */
@Mixin(value = DropAmount.class, remap = false)
abstract class DropAmountMixin {
	@Inject(method = "drop", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$ask(Hero hero, Item item, int amount, CallbackInfoReturnable<Boolean> cir) {
		if (!NetGame.active()) return;
		NetGame.drop(item, amount);
		cir.setReturnValue(true);
	}
}
