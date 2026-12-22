package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;

/** A network game is the host's. Nothing about it may touch this player's own saves. */
@Mixin(Dungeon.class)
abstract class DungeonMixin {
	@Inject(method = {"saveAll", "saveGame", "saveLevel", "deleteGame", "fail"}, at = @At("HEAD"), cancellable = true, require = 5)
	private static void spdcoop$noSaves(CallbackInfo ci) {
		if (NetGame.active()) ci.cancel();
	}
}
