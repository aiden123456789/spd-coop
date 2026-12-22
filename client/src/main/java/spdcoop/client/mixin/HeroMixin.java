package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.client.NetGame;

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
	private void spdcoop$noSearch(boolean intentional, CallbackInfoReturnable<Boolean> cir) {
		if (!NetGame.active()) return;
		if (intentional) NetGame.notYet();
		cir.setReturnValue(false);
	}

	/** Standing still is how a real-time hero rests, so there is nothing to ask for. */
	@Inject(method = {"rest", "resume", "upgradeTalent"}, at = @At("HEAD"), cancellable = true, require = 3)
	private void spdcoop$noRules(CallbackInfo ci) {
		if (NetGame.active()) ci.cancel();
	}
}
