package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Through;

/** A hero who is knocked back is no shot, and bumps into the other players. */
@Mixin(WandOfBlastWave.class)
abstract class ThrownBackMixin {
	@Inject(method = "throwChar", at = @At("HEAD"))
	private static void spdcoop$block(Char ch, Ballistica way, int power, boolean closeDoors, boolean collideDmg, Object cause, CallbackInfo ci) { Through.block(way); }
}
