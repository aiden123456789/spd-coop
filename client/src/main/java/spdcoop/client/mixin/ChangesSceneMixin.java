package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.ChangesScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.Pages;

/** The changes of Pixel Dungeon Together, instead of those of the game it is made from. */
@Mixin(ChangesScene.class)
abstract class ChangesSceneMixin extends PixelScene {
	@Inject(method = "create", at = @At("HEAD"), cancellable = true)
	private void spdcoop$ours(CallbackInfo ci) {
		super.create();
		Pages.changes(this);
		ci.cancel();
	}
}
