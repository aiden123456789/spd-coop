package spdcoop.server.headless.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.api.Players;
import spdcoop.realtime.Owners;

/** A creature that was made a rat is as weak as the talents of who did it say, and follows who won it over. */
@Mixin(Ratmogrify.TransmogRat.class)
abstract class OwnRatMixin {
	@Inject(method = "setup", at = @At("TAIL"))
	private void spdcoop$by(Mob original, CallbackInfo ci) { Owners.claim((Mob) (Object) this); }

	@Inject(method = "makeAlly", at = @At("HEAD"))
	private void spdcoop$won(CallbackInfo ci) { Owners.claim((Mob) (Object) this); }

	@WrapMethod(method = "damageRoll")
	private int spdcoop$weak(Operation<Integer> rules) {
		Hero by = Owners.of((Mob) (Object) this);
		if (by == null || by == Dungeon.hero) return rules.call();
		int[] roll = new int[1];
		Players.as.accept(by, () -> roll[0] = rules.call());
		return roll[0];
	}
}
