package spdcoop.soundtrack.mixin;

import com.watabou.noosa.Game;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.soundtrack.Soundtrack;

/** Lets go of our recordings when the game closes. */
@Mixin(Game.class)
abstract class GameMixin {
	@Inject(method = "destroy", at = @At("TAIL"))
	private void spdcoop$close(CallbackInfo ci) { Soundtrack.close(); }
}
