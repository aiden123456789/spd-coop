package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.controller.GamePad;

@Mixin(GameScene.class)
abstract class GamePadMixin {
	@Unique private GamePad spdcoop$pad;

	@Inject(method = "create", at = @At("TAIL"))
	private void spdcoop$attach(CallbackInfo ci) {
		spdcoop$pad = new GamePad();
		KeyEvent.addKeyListener(spdcoop$pad);
	}

	@Inject(method = "destroy", at = @At("HEAD"))
	private void spdcoop$detach(CallbackInfo ci) {
		if (spdcoop$pad != null) KeyEvent.removeKeyListener(spdcoop$pad);
		spdcoop$pad = null;
	}
}
