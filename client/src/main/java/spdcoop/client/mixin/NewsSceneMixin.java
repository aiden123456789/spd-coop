package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.NewsScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.Pages;

/** The news there are about Pixel Dungeon Together, instead of those about the game it is made from. */
@Mixin(NewsScene.class)
abstract class NewsSceneMixin extends PixelScene {
	@Inject(method = "create", at = @At("HEAD"), cancellable = true)
	private void spdcoop$ours(CallbackInfo ci) {
		super.create();
		Pages.news(this);
		ci.cancel();
	}
}
