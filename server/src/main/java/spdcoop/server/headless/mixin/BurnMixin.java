package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Loot;

/** Fire burns everyone's things. */
@Mixin(Fire.class)
abstract class BurnMixin {
	@Inject(method = "burn", at = @At("TAIL"))
	private static void spdcoop$others(int pos, CallbackInfo ci) { Loot.others(pos, Heap::burn); }
}
