package spdcoop.revive.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.revive.Fallen;
import spdcoop.revive.Revive;

/** Goes down instead of ending the run, and helps up a teammate where it would pick up an item. */
@Mixin(Hero.class)
abstract class HeroMixin {
	@Shadow private void ready() { throw new AssertionError(); }

	/** After the ankhs have had their say, and before the game's clock is wound back for a game over. */
	@Inject(method = "die", cancellable = true,
			at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;fixTime()V"))
	private void spdcoop$goDown(Object cause, CallbackInfo ci) {
		Hero self = (Hero) (Object) this;
		if (!Revive.fall(self)) return;
		GLog.n(self.name() + " is down!");
		ci.cancel();
	}

	@Inject(method = "actPickUp", at = @At("HEAD"), cancellable = true)
	private void spdcoop$helpUp(HeroAction.PickUp action, CallbackInfoReturnable<Boolean> cir) {
		Hero self = (Hero) (Object) this;
		if (self.pos != action.dst) return;
		Fallen body = Revive.at(self.pos);
		if (body == null) return;
		String why = Revive.help(self);
		if (why == null) {
			self.curAction = null;
			GLog.p(body.hero().name() + " is back up!");
		} else {
			GLog.w(why);
			ready();
		}
		cir.setReturnValue(false);
	}
}
