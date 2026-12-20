package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.realtime.Combat;

/** Puts the online version's wind-up and cooldown in front of Mob's attacks. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob$Hunting")
abstract class MobHuntingMixin {
	@WrapOperation(method = "act", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/mobs/Mob;doAttack(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;)Z"))
	private boolean spdcoop$gate(Mob mob, Char enemy, Operation<Boolean> attack) {
		return Combat.enemyAttack(mob, enemy, () -> attack.call(mob, enemy));
	}
}
