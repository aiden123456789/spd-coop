package spdcoop.dropamount.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.dropamount.DropAmount;

/** The Drop action on a stack opens the amount window instead of dropping everything. */
@Mixin(Item.class)
abstract class ItemMixin {
	@Inject(method = "execute(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;Ljava/lang/String;)V", cancellable = true,
			at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/items/Item;doDrop(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;)V"))
	private void spdcoop$howMany(Hero hero, String action, CallbackInfo ci) {
		if (DropAmount.ask(hero, (Item) (Object) this)) ci.cancel();
	}
}
