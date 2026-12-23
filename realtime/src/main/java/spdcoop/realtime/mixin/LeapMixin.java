package spdcoop.realtime.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdcoop.realtime.Through;

/** The gladiator leaps to the cell before the enemy. No two heroes on one cell. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo$2")
abstract class LeapMixin {
	@ModifyArg(method = "onSelect", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/mechanics/Ballistica;<init>(III)V"), index = 2)
	private int spdcoop$lands(int params) { return params | Through.LANDS; }
}
