package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** It goes as far as the rogue can see. */
@Mixin(SmokeBomb.class)
abstract class SmokeBombMixin {
	@ModifyArg(method = "activate", at = @At(value = "INVOKE", target = "Lcom/watabou/utils/PathFinder;buildDistanceMap(I[ZI)V"), index = 2)
	private int spdcoop$far(int limit) { return 100_000; }
}
