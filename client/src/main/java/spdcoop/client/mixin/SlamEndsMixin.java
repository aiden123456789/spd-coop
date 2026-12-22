package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;

/** The same for the rocks a DM-300 brings down. See {@link AttackEndsMixin}. */
@Mixin(DM300.class)
abstract class SlamEndsMixin {
	@Inject(method = "onSlamComplete", at = @At("HEAD"), cancellable = true)
	private void spdcoop$onlyShow(CallbackInfo ci) {
		if (NetGame.active()) ci.cancel();
	}
}
