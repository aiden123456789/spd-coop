package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import java.util.LinkedHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.client.NetGame;
import spdcoop.net.Messages;

/** In a network game the hero's orders go to the host instead of to the rules here. */
@Mixin(Hero.class)
abstract class HeroMixin {
	/** Clicks, movement keys and the attack and pick-up buttons all come through here. */
	@Inject(method = "handle", at = @At("HEAD"), cancellable = true)
	private void spdcoop$ask(int cell, CallbackInfoReturnable<Boolean> cir) {
		if (!NetGame.active()) return;
		NetGame.act(cell);
		cir.setReturnValue(false);
	}

	@Inject(method = "search", at = @At("HEAD"), cancellable = true)
	private void spdcoop$search(boolean intentional, CallbackInfoReturnable<Boolean> cir) {
		if (!NetGame.active()) return;
		if (intentional) NetGame.order(Messages.Order.SEARCH, "");
		cir.setReturnValue(false);
	}

	@Inject(method = "rest", at = @At("HEAD"), cancellable = true)
	private void spdcoop$rest(boolean full, CallbackInfo ci) {
		if (!NetGame.active()) return;
		NetGame.order(Messages.Order.WAIT, "");
		ci.cancel();
	}

	@Inject(method = "upgradeTalent", at = @At("HEAD"), cancellable = true)
	private void spdcoop$talent(Talent talent, CallbackInfo ci) {
		if (!NetGame.active()) return;
		NetGame.order(Messages.Order.TALENT, talent.name());
		// The button counts points while the answer is on its way; the host has the last word.
		for (LinkedHashMap<Talent, Integer> tier : ((Hero) (Object) this).talents) tier.computeIfPresent(talent, (t, n) -> n + 1);
		ci.cancel();
	}

	@Inject(method = "resume", at = @At("HEAD"), cancellable = true)
	private void spdcoop$noRules(CallbackInfo ci) {
		if (NetGame.active()) ci.cancel();
	}
}
