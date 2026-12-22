package spdcoop.revive.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.revive.Revive;

/** Whatever killed the hero also records a lost run. A downed hero has not lost it yet. */
@Mixin(Dungeon.class)
abstract class DungeonMixin {
	@Inject(method = "fail", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$notOverYet(Object cause, CallbackInfo ci) {
		if (Revive.isDown(Dungeon.hero)) ci.cancel();
	}
}
