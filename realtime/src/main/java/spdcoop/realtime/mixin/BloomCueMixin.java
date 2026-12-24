package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.SoundCue;

/** A seed that is thrown, or planted by hand, grows. Wands and sandals make plants with the same sound of the game. */
@Mixin(Plant.Seed.class)
abstract class BloomCueMixin {
	@Inject(method = "onThrow", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/levels/Level;plant(Lcom/shatteredpixel/shatteredpixeldungeon/plants/Plant$Seed;I)Lcom/shatteredpixel/shatteredpixeldungeon/plants/Plant;"))
	private void spdcoop$cue(int cell, CallbackInfo ci) { SoundCue.play(SoundCue.BLOOM); }
}
