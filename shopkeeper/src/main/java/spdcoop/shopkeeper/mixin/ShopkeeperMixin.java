package spdcoop.shopkeeper.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.shopkeeper.Provoke;

/** The first harm still only earns a warning. Where the original would then leave, he fights. */
@Mixin(Shopkeeper.class)
abstract class ShopkeeperMixin {
	@Redirect(method = "processHarm", at = @At(value = "INVOKE",
			target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/mobs/npcs/Shopkeeper;flee()V"))
	private void spdcoop$fight(Shopkeeper self) {
		Provoke.start(self);
	}
}
