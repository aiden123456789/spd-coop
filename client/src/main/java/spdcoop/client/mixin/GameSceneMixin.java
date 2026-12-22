package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.Group;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.GameSceneParts;
import spdcoop.client.NetGame;

@Mixin(GameScene.class)
abstract class GameSceneMixin {
	@Shadow private Group mobs;

	@Inject(method = "create", at = @At("TAIL"))
	private void spdcoop$guests(CallbackInfo ci) {
		GameSceneParts.mobs(mobs);
		NetGame.sceneReady();
	}

	@Inject(method = "destroy", at = @At("HEAD"))
	private void spdcoop$gone(CallbackInfo ci) { GameSceneParts.mobs(null); }
}
