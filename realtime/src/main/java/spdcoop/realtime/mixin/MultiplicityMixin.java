package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Multiplicity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.RealTime;

/**
 * The curse that copies an enemy, and the Corrupting enchantment, which makes an ally of a copy of whom it killed. First the original sets
 * everyone's clock back to about zero, as the copy's time is added to that. It does so with a blow, in the middle of a step here. The step's own clock knew nothing of it, and everyone had to catch up: hundreds
 * of turns in a moment, in which hunger grew and weapons, wands and artifacts charged. With a host the clocks stayed, but the copy
 * stood still for as long as the floor had been running. So the clocks stay, and only the copy's own is set back.
 */
@Mixin(Multiplicity.class)
abstract class MultiplicityMixin {
	@WrapOperation(method = "duplicate", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;fixTime()V"))
	private static void spdcoop$keepTime(Operation<Void> back) { if (!RealTime.active()) back.call(); }

	@Inject(method = "duplicate", at = @At("RETURN"))
	private static void spdcoop$fromNow(Mob of, CallbackInfoReturnable<Mob> cir) {
		if (RealTime.active() && cir.getReturnValue() != null) cir.getReturnValue().clearTime();
	}
}
