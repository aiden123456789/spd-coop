package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.controller.GlyphStrip;
import spdcoop.controller.PaneFrame;

/** Adds the controller's place in the inventory, and the row of its buttons along the bottom. */
@Mixin(GameScene.class)
abstract class PadHintsMixin extends PixelScene {
	@Inject(method = "create", at = @At("TAIL"))
	private void spdcoop$hints(CallbackInfo ci) {
		PaneFrame frame = new PaneFrame();
		frame.camera = uiCamera;
		add(frame);
		GlyphStrip strip = new GlyphStrip(getCommonInsets().bottom);
		strip.camera = uiCamera;
		add(strip);
	}
}
