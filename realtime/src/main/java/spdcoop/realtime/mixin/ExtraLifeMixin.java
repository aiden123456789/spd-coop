package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Lives;

/** After the ankhs, and instead of the end of the run. */
@Mixin(Hero.class)
abstract class ExtraLifeMixin {
	@Inject(method = "die", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;fixTime()V"), cancellable = true)
	private void spdcoop$another(Object cause, CallbackInfo ci) {
		if (Lives.offers()) {
			Lives.fall((Hero) (Object) this, cause);
			ci.cancel();
		} else if (Lives.none() != null) {
			GLog.w(Lives.none());
		}
	}
}
