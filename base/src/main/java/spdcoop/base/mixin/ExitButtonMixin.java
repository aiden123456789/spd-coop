package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.watabou.input.GameAction;
import com.watabou.noosa.Game;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.base.Back;

/** The button in the corner. Esc presses it, which on the title closed the game. From the heroes it goes back one screen, not two. */
@Mixin(ExitButton.class)
abstract class ExitButtonMixin {
	@Inject(method = "keyAction", at = @At("HEAD"), cancellable = true)
	private void spdcoop$noKey(CallbackInfoReturnable<GameAction> cir) {
		if (Game.scene() instanceof TitleScene) cir.setReturnValue(null);
	}

	@Inject(method = "onClick", at = @At("HEAD"), cancellable = true)
	private void spdcoop$oneBack(CallbackInfo ci) {
		if (!(Game.scene() instanceof HeroSelectScene)) return;
		Back.fromHeroes();
		ci.cancel();
	}
}
