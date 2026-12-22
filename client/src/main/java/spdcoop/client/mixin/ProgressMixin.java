package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;

/**
 * The journal and badges belong to solo play and are not written during a network game. The title
 * screen does not load the journal, so a game joined from there would replace it with an empty one.
 */
@Mixin({Badges.class, Journal.class})
abstract class ProgressMixin {
	@Inject(method = "saveGlobal(Z)V", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$noProgress(CallbackInfo ci) {
		if (NetGame.active()) ci.cancel();
	}
}
