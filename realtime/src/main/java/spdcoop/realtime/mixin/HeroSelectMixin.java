package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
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
import spdcoop.realtime.ui.LivesButton;

/** Puts the difficulty and the extra lives beside the start button of a new game. */
@Mixin(HeroSelectScene.class)
abstract class HeroSelectMixin extends PixelScene {
	@Shadow private IconButton btnOptions;
	@Shadow private float uiAlpha;

	@Unique private DifficultyButton spdcoop$difficulty;
	@Unique private LivesButton spdcoop$lives;

	@Inject(method = "create", at = @At("TAIL"))
	private void spdcoop$offer(CallbackInfo ci) {
		float high = DifficultyButton.HEIGHT, both = LivesButton.WIDTH;
		if (Settings.realTime()) {
			spdcoop$difficulty = new DifficultyButton();
			both += DifficultyButton.WIDTH + 1;
		}
		spdcoop$lives = new LivesButton();
		// Wide screens: the end of the start row. Tall ones: in the middle, over the start button.
		float x = landscape() ? btnOptions.right() + 1 : (Camera.main.width - both) / 2f;
		float y = landscape() ? btnOptions.top() : btnOptions.top() - high - 6;
		if (spdcoop$difficulty != null) {
			spdcoop$difficulty.setRect(x, y, DifficultyButton.WIDTH, high);
			align(spdcoop$difficulty);
			add(spdcoop$difficulty);
			x += DifficultyButton.WIDTH + 1;
		}
		spdcoop$lives.setRect(x, y, LivesButton.WIDTH, high);
		align(spdcoop$lives);
		add(spdcoop$lives);
	}

	/** Fades along with everything around it. */
	@Inject(method = "updateFade", at = @At("TAIL"))
	private void spdcoop$fade(CallbackInfo ci) {
		float alpha = GameMath.gate(0f, uiAlpha, 1f);
		for (StyledButton b : new StyledButton[] {spdcoop$difficulty, spdcoop$lives}) {
			if (b == null) continue;
			b.enable(alpha != 0);
			b.alpha(alpha);
		}
	}
}
