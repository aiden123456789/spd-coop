package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.realtime.Combat;

/** Puts the online version's wind-up and cooldown in front of RipperDemon's attacks. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon$Hunting")
abstract class RipperHuntingMixin {
	@WrapOperation(method = "act", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/mobs/RipperDemon;doAttack(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;)Z"))
	private boolean spdcoop$gate(RipperDemon mob, Char enemy, Operation<Boolean> attack) {
		return Combat.enemyAttack(mob, enemy, () -> attack.call(mob, enemy));
	}
}
