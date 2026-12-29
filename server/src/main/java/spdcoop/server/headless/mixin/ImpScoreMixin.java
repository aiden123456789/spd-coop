package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The vault counts once for the run, as well as anybody did in it: a friend who comes out later with less does not close the Imp's shop. */
@Mixin(Imp.Quest.class)
abstract class ImpScoreMixin {
	@Shadow private static int score;
	@Unique private static int spdcoop$best;

	@Inject(method = "complete", at = @At("HEAD"))
	private static void spdcoop$before(int now, CallbackInfo ci) { spdcoop$best = score; }

	@Inject(method = "complete", at = @At("TAIL"))
	private static void spdcoop$after(int now, CallbackInfo ci) {
		Statistics.questScores[3] -= Math.min(now, spdcoop$best);
		score = Math.max(now, spdcoop$best);
	}
}
