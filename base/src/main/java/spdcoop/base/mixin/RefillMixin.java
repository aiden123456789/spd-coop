package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.base.Refill;

@Mixin(GameScene.class)
abstract class RefillMixin {
	@Inject(method = "update", at = @At("HEAD"))
	private void spdcoop$refill(CallbackInfo ci) { Refill.frame(); }
}
