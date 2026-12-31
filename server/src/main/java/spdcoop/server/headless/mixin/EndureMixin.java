package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import spdcoop.api.Players;

/** Shrug It Off counts for the warrior who endures, also when a friend stands nearer to the enemy. */
@Mixin(Endure.EndureTracker.class)
abstract class EndureMixin extends Buff {
	@WrapMethod(method = "adjustDamageTaken")
	private float spdcoop$theirs(float damage, Operation<Float> rules) {
		if (!(target instanceof Hero h)) return rules.call(damage);
		float[] left = new float[1];
		Players.as.accept(h, () -> left[0] = rules.call(damage));
		return left[0];
	}
}
