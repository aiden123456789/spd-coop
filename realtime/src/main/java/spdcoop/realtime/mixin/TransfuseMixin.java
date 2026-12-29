package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfTransfusion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The wand of transfusion heals another player as it does any ally. The original only knows of creatures. */
@Mixin(WandOfTransfusion.class)
abstract class TransfuseMixin {
	@WrapOperation(method = "onZap", at = @At(value = "CONSTANT", args = "classValue=com/shatteredpixel/shatteredpixeldungeon/actors/mobs/Mob"))
	private boolean spdcoop$friend(Object hit, Operation<Boolean> original) { return original.call(hit) || hit instanceof Hero; }
}
