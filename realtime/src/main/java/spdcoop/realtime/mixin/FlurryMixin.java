package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdcoop.realtime.RealTime;

/** The monk can use her flurry once a turn. In the original no time passes until she does something else, and here it always does. */
@Mixin(targets = {"com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy$MonkAbility$Flurry$1", "com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy$MonkAbility$Flurry$1$1"})
abstract class FlurryMixin {
	@ModifyArg(method = "call", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/buffs/Buff;affect(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;Ljava/lang/Class;F)Lcom/shatteredpixel/shatteredpixeldungeon/actors/buffs/FlavourBuff;"), index = 2)
	private float spdcoop$once(float turns) { return RealTime.active() ? Actor.TICK : turns; }
}
