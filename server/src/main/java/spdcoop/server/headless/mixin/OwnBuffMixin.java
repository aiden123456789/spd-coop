package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.Owners;

/** An effect remembers which hero it comes from. */
@Mixin(Buff.class)
abstract class OwnBuffMixin {
	@Inject(method = "attachTo", at = @At("RETURN"))
	private void spdcoop$by(Char target, CallbackInfoReturnable<Boolean> cir) { if (cir.getReturnValueZ()) Owners.attached((Buff) (Object) this); }
}
