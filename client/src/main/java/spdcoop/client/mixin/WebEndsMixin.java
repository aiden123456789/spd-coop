package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Spinner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;

/** The same for a spinner's web. See {@link AttackEndsMixin}. */
@Mixin(Spinner.class)
abstract class WebEndsMixin {
	@Inject(method = "shootWeb", at = @At("HEAD"), cancellable = true)
	private void spdcoop$onlyShow(CallbackInfo ci) {
		if (NetGame.active()) ci.cancel();
	}
}
