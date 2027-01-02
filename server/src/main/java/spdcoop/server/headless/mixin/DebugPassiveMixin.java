package spdcoop.server.headless.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.server.DebugRoom;

/** In a debug room whose enemies are passive they go after nobody. Whoever scares one is still run away from. */
@Mixin(Mob.class)
abstract class DebugPassiveMixin {
	@WrapOperation(method = "act", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/mobs/Mob;chooseEnemy()Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;"))
	private Char spdcoop$nobody(Mob self, Operation<Char> rules) {
		if (DebugRoom.passive && self.alignment == Char.Alignment.ENEMY && self.buff(Terror.class) == null && self.buff(Dread.class) == null) return null;
		return rules.call(self);
	}
}
