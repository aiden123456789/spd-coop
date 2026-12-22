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
import spdcoop.api.Difficulty;
import spdcoop.realtime.Settings;
import spdcoop.realtime.ui.DifficultyButton;
import spdcoop.realtime.ui.SlowCombatButton;

/** Puts the difficulty and the combat pace beside the start button of a new game. */
@Mixin(HeroSelectScene.class)
abstract class HeroSelectMixin extends PixelScene {
	@Shadow private IconButton btnOptions;
	@Shadow private float uiAlpha;

	@Unique private DifficultyButton spdcoop$difficulty;
	@Unique private SlowCombatButton spdcoop$slowCombat;

	@Inject(method = "create", at = @At("TAIL"))
	private void spdcoop$offer(CallbackInfo ci) {
		if (!Settings.realTime()) return;
		DifficultyButton b = new DifficultyButton(this::spdcoop$pace);
		// Wide screens: the end of the start row. Tall ones: in the middle, over the start button.
		float x = landscape() ? btnOptions.right() + 1 : (Camera.main.width - DifficultyButton.WIDTH) / 2f;
		float y = landscape() ? btnOptions.top() : btnOptions.top() - DifficultyButton.HEIGHT - 6;
		b.setRect(x, y, DifficultyButton.WIDTH, DifficultyButton.HEIGHT);
		align(b);
		add(b);
		spdcoop$difficulty = b;

		SlowCombatButton s = new SlowCombatButton();
		// Beside the difficulty where there is room, and over it where there isn't.
		boolean fits = landscape() && b.right() + 1 + DifficultyButton.WIDTH <= Camera.main.width - 2;
		s.setRect(fits ? b.right() + 1 : b.left(), fits ? b.top() : b.top() - DifficultyButton.HEIGHT - 1, DifficultyButton.WIDTH, DifficultyButton.HEIGHT);
		align(s);
		add(s);
		spdcoop$slowCombat = s;
		spdcoop$pace();
	}

	/** Slow combat is a choice on Normal only. */
	@Unique
	private void spdcoop$pace() {
		boolean normal = Settings.chosenDifficulty() == Difficulty.NORMAL;
		spdcoop$slowCombat.visible = normal;
		spdcoop$slowCombat.enable(normal && uiAlpha > 0);
	}

	/** Fades along with everything around it. */
	@Inject(method = "updateFade", at = @At("TAIL"))
	private void spdcoop$fade(CallbackInfo ci) {
		if (spdcoop$slowCombat == null) return;
		float alpha = GameMath.gate(0f, uiAlpha, 1f);
		spdcoop$difficulty.enable(alpha != 0);
		spdcoop$difficulty.alpha(alpha);
		spdcoop$pace();
		spdcoop$slowCombat.alpha(alpha);
	}
}
