package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Corrupting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtActor;

/** Whoever a Corrupting weapon has won over acts from now on. The original counts on the clock being at about zero, see {@link MultiplicityMixin}; else they would stand still. */
@Mixin(Corrupting.CorruptingTracker.class)
abstract class CorruptedMixin {
	@WrapOperation(method = "detach", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/mobs/Mob;timeToNow()V"))
	private void spdcoop$now(Mob ally, Operation<Void> original) {
		if (RealTime.active()) ((RtActor) ally).spdcoop$rtTime(0); // now is added as they join
		else original.call(ally);
	}
}
