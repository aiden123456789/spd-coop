package spdcoop.shopkeeper.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ImpShopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.shopkeeper.KeeperSprites;

/** The imp's picture, plus a punch. */
@Mixin(ImpShopkeeper.class)
abstract class ImpShopkeeperMixin extends Shopkeeper {
	@Inject(method = "<init>", at = @At("RETURN"))
	private void spdcoop$sprite(CallbackInfo ci) {
		spriteClass = KeeperSprites.Imp.class;
	}
}
