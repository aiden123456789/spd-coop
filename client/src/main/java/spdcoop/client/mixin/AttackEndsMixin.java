package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;

/** In a network game an attack is only shown here. The host has already struck the blow. */
@Mixin(Mob.class)
abstract class AttackEndsMixin {
	@Inject(method = "onAttackComplete", at = @At("HEAD"), cancellable = true)
	private void spdcoop$onlyShow(CallbackInfo ci) {
		if (NetGame.active()) ci.cancel();
	}
}
