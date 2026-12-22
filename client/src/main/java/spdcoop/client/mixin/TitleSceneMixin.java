package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.TitleButton;

@Mixin(TitleScene.class)
abstract class TitleSceneMixin extends PixelScene {
	@Inject(method = "create", at = @At("TAIL"))
	private void spdcoop$multiplayer(CallbackInfo ci) { TitleButton.addTo(this); }
}
