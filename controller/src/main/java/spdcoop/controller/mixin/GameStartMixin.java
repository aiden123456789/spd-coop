package spdcoop.controller.mixin;

import com.badlogic.gdx.controllers.ControllerListener;
import com.badlogic.gdx.controllers.Controllers;
import com.watabou.noosa.Game;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.controller.Pads;

/** Two libraries reading the same controllers would get in each other's way: with SDL the other one stays off. */
@Mixin(Game.class)
abstract class GameStartMixin {
	@Redirect(method = "create", at = @At(value = "INVOKE", target = "Lcom/badlogic/gdx/controllers/Controllers;addListener(Lcom/badlogic/gdx/controllers/ControllerListener;)V"))
	private void spdcoop$listen(ControllerListener listener) {
		if (!Pads.usesSdl()) Controllers.addListener(listener);
	}
}
