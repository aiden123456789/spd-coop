package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.watabou.input.ControllerHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.controller.PadSettings;

/** A short buzz when the hero is hurt, a longer one at low health. Controller players only. */
@Mixin(Hero.class)
abstract class HeroVibrateMixin {
	@Inject(method = "damage", at = @At("TAIL"))
	private void spdcoop$buzz(int dmg, Object src, CallbackInfo ci) {
		Hero h = (Hero) (Object) this;
		if (dmg <= 0 || !ControllerHandler.controllerActive || !PadSettings.vibration() || !ControllerHandler.vibrationSupported()) return;
		ControllerHandler.vibrate(h.HP * 4 <= h.HT ? 250 : 60);
	}
}
