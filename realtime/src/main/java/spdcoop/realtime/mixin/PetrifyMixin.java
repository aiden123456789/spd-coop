package spdcoop.realtime.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdcoop.realtime.RealTime;

/**
 * A cursed wand may take its user out of time for 100 turns. The original runs through them in a moment. Here they would
 * pass one by one while the player can only look on, so there are fewer.
 */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand$Petrify")
abstract class PetrifyMixin {
	@ModifyArg(method = "effect", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/buffs/Buff;affect(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;Ljava/lang/Class;F)Lcom/shatteredpixel/shatteredpixeldungeon/actors/buffs/FlavourBuff;"), index = 2)
	private float spdcoop$shorter(float turns) { return RealTime.active() ? 20f : turns; }
}
