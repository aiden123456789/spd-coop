package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdcoop.realtime.Through;

/** The stone of blink takes a hero to the cell before whatever it hits. No two heroes on one cell. */
@Mixin(StoneOfBlink.class)
abstract class BlinkMixin {
	@ModifyArg(method = "throwPos", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/mechanics/Ballistica;<init>(III)V"), index = 2)
	private int spdcoop$lands(int params) { return params | Through.LANDS; }
}
