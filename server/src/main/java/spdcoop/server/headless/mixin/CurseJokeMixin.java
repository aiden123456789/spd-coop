package spdcoop.server.headless.mixin;

import com.watabou.noosa.Game;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** One curse pretends to be a crash and closes the game. In a shared game only its window closes. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand$AbortRetryFail$1$1")
abstract class CurseJokeMixin {
	@Redirect(method = "onSelect", at = @At(value = "INVOKE", target = "Lcom/watabou/noosa/Game;finish()V"))
	private void spdcoop$playOn(Game game) {}
}
