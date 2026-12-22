package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;

/** The quickslots and bags use an item's default action through this one method. */
@Mixin(Item.class)
abstract class ItemMixin {
	@Inject(method = "execute(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;)V", at = @At("HEAD"), cancellable = true)
	private void spdcoop$ask(Hero hero, CallbackInfo ci) {
		Item self = (Item) (Object) this;
		if (NetGame.active() && NetGame.use(self, self.defaultAction())) ci.cancel();
	}
}
