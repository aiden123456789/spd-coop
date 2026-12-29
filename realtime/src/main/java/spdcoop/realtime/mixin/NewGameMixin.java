package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.api.AbilityChoice;
import spdcoop.realtime.Ranged;
import spdcoop.realtime.Settings;

/** Only a new game runs this. A loaded one keeps the difficulty it was started with. */
@Mixin(Dungeon.class)
abstract class NewGameMixin {
	@Inject(method = "init", at = @At("TAIL"))
	private static void spdcoop$difficulty(CallbackInfo ci) {
		Settings.newGame();
		Ranged.newGame();
		AbilityChoice.choose(Dungeon.hero, null); // the same seed again
	}
}
