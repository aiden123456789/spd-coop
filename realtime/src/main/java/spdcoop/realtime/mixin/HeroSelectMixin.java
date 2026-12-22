package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.watabou.noosa.Camera;
import com.watabou.utils.GameMath;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Settings;
import spdcoop.realtime.ui.DifficultyButton;

/** Puts the difficulty beside the start button of a new game. */
@Mixin(HeroSelectScene.class)
abstract class HeroSelectMixin extends PixelScene {
	@Shadow private IconButton btnOptions;
	@Shadow private float uiAlpha;

	@Unique private DifficultyButton spdcoop$difficulty;

	@Inject(method = "create", at = @At("TAIL"))
	private void spdcoop$offer(CallbackInfo ci) {
		if (!Settings.realTime()) return;
		DifficultyButton b = new DifficultyButton();
		// Wide screens: the end of the start row. Tall ones: in the middle, over the start button.
		float x = landscape() ? btnOptions.right() + 1 : (Camera.main.width - DifficultyButton.WIDTH) / 2f;
		float y = landscape() ? btnOptions.top() : btnOptions.top() - DifficultyButton.HEIGHT - 6;
		b.setRect(x, y, DifficultyButton.WIDTH, DifficultyButton.HEIGHT);
		align(b);
		add(b);
		spdcoop$difficulty = b;
	}

	/** Fades along with everything around it. */
	@Inject(method = "updateFade", at = @At("TAIL"))
	private void spdcoop$fade(CallbackInfo ci) {
		if (spdcoop$difficulty == null) return;
		float alpha = GameMath.gate(0f, uiAlpha, 1f);
		spdcoop$difficulty.enable(alpha != 0);
		spdcoop$difficulty.alpha(alpha);
	}
}
