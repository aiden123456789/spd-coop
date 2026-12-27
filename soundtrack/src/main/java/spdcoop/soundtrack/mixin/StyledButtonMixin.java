package spdcoop.soundtrack.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.api.DungeonButton;
import spdcoop.soundtrack.Soundtrack;

/** All buttons play the same sound of the game, so this says which one it is. */
@Mixin(StyledButton.class)
abstract class StyledButtonMixin {
	@Inject(method = "onPointerDown", at = @At("HEAD"))
	private void spdcoop$which(CallbackInfo ci) { Soundtrack.entering = (Object) this instanceof DungeonButton b && b.enters(); }

	@Inject(method = "onPointerDown", at = @At("RETURN"))
	private void spdcoop$told(CallbackInfo ci) { Soundtrack.entering = false; }
}
