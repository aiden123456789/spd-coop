package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Loot;

/** A shopkeeper who goes takes everyone's goods along. */
@Mixin(Shopkeeper.class)
abstract class ShopClosedMixin {
	@Inject(method = "destroy", at = @At("TAIL"))
	private void spdcoop$all(CallbackInfo ci) { Loot.shopClosed(); }
}
