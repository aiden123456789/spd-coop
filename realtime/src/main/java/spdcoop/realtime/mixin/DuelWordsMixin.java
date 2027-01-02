package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.RealTime;

/** With others in the game nobody is frozen for a duel. */
@Mixin(Challenge.DuelParticipant.class)
abstract class DuelWordsMixin {
	@Shadow private int left;

	@Inject(method = "desc", at = @At("RETURN"), cancellable = true)
	private void spdcoop$words(CallbackInfoReturnable<String> cir) {
		if (RealTime.replica != null) cir.setReturnValue("This character is fighting a duel, one on one in an alternate dimension.\n\nIt lasts until its time is over or one of the two falls. Then each comes back to the nearest free tile.\n\nTurns remaining: " + left + ".");
	}
}
