package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.realtime.Combat;

/**
 * The chance a wandering enemy notices you is rolled once per turn. Real-time turns are shorter, so on
 * a turn of s seconds the roll happens only with chance s, keeping the rate per second.
 */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob$Wandering")
abstract class WanderingRollMixin {
	@Shadow @Final Mob this$0;

	@WrapOperation(method = "act", at = @At(value = "INVOKE", target = "Lcom/watabou/utils/Random;Float()F"))
	private float spdcoop$perSecond(Operation<Float> roll) {
		return Combat.rollThisTurn(this$0) ? roll.call() : 1f;
	}
}
