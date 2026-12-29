package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.server.Loot;

/** Frost freezes everyone's things. */
@Mixin(Freezing.class)
abstract class FreezeMixin {
	@Inject(method = "freeze", at = @At("TAIL"))
	private static void spdcoop$others(int cell, CallbackInfo ci) { Loot.others(cell, Heap::freeze); }

	@Inject(method = "affect", at = @At("RETURN"))
	private static void spdcoop$others(int cell, CallbackInfoReturnable<Boolean> cir) { Loot.others(cell, Heap::freeze); }
}
