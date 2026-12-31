package spdcoop.server.headless.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import spdcoop.api.Players;
import spdcoop.realtime.Owners;

/** The shield from a marked enemy goes to the rogue who marked it. */
@Mixin(DeathMark.DeathMarkTracker.class)
abstract class DeathMarkEndsMixin extends Buff {
	@WrapMethod(method = "detach")
	private void spdcoop$ends(Operation<Void> rules) { spdcoop$as(rules); }

	@WrapMethod(method = "detachOnDeath")
	private void spdcoop$dies(Operation<Void> rules) { spdcoop$as(rules); }

	@Unique
	private void spdcoop$as(Operation<Void> rules) {
		Hero rogue = Owners.of(this);
		if (rogue == null || rogue == Dungeon.hero) rules.call();
		else Players.as.accept(rogue, rules::call);
	}
}
