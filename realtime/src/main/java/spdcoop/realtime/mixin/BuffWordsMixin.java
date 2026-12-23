package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import spdcoop.realtime.TurnsLeft;

/** The same for effects that keep count themselves, where they are described. */
@Mixin(Buff.class)
abstract class BuffWordsMixin {
	@ModifyVariable(method = "dispTurns(F)Ljava/lang/String;", at = @At("HEAD"), argsOnly = true)
	private float spdcoop$whole(float turns) { return TurnsLeft.counts() ? TurnsLeft.whole(turns) : turns; }
}
