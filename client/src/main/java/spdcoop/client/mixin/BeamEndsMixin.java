package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;

/** The same for the beam of an Evil Eye. See {@link AttackEndsMixin}. */
@Mixin(Eye.class)
abstract class BeamEndsMixin {
	@Inject(method = "deathGaze", at = @At("HEAD"), cancellable = true)
	private void spdcoop$onlyShow(CallbackInfo ci) {
		if (NetGame.active()) ci.cancel();
	}
}
