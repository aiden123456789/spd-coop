package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.Sips;

/** A second click does not drink a second potion. See {@link Sips}. */
@Mixin(Potion.class)
abstract class PotionMixin {
	@Inject(method = "execute", at = @At("HEAD"), cancellable = true)
	private void spdcoop$twice(Hero hero, String action, CallbackInfo ci) {
		if (RealTime.replica != null || !Potion.AC_DRINK.equals(action)) return; // the host decides, and tells the player
		String why = Sips.refusal(hero, (Potion) (Object) this);
		if (why == null) return;
		GameScene.cancel(); // whatever was being aimed, as with any other item
		GLog.w(why);
		ci.cancel();
	}

	@Inject(method = "drink", at = @At("TAIL"))
	private void spdcoop$drunk(Hero hero, CallbackInfo ci) { Sips.drunk(hero, (Potion) (Object) this); }
}
