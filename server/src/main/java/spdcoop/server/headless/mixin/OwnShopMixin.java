package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.ImpShopRoom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Loot;

/** The imp opens his shop on a floor that is there already. */
@Mixin(ImpShopRoom.class)
abstract class OwnShopMixin {
	@Inject(method = "spawnShop", at = @At("TAIL"))
	private void spdcoop$own(Level level, CallbackInfo ci) { Loot.shopOpened(); }
}
