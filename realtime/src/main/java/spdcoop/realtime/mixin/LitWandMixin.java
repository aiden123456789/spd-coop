package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.HolyShare;

/** Everybody's wands set off a priest's light. */
@Mixin(Wand.class)
abstract class LitWandMixin {
	@Inject(method = "wandProc(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;II)V", at = @At("HEAD"))
	private static void spdcoop$touched(Char target, int level, int charges, CallbackInfo ci) { HolyShare.touched(target); }
}
