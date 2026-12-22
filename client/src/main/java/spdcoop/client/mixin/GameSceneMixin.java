package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import com.watabou.noosa.Group;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.GameSceneParts;
import spdcoop.client.NetGame;

@Mixin(GameScene.class)
abstract class GameSceneMixin extends PixelScene {
	@Shadow private Group mobs;
	@Shadow private Group gases;
	@Shadow private StatusPane status;

	@Inject(method = "create", at = @At("TAIL"))
	private void spdcoop$guests(CallbackInfo ci) {
		GameSceneParts.layers(mobs, gases);
		if (NetGame.active()) GameSceneParts.addPortraits(this, status);
		NetGame.sceneReady();
	}

	@Inject(method = "destroy", at = @At("HEAD"))
	private void spdcoop$gone(CallbackInfo ci) { GameSceneParts.layers(null, null); }
}
