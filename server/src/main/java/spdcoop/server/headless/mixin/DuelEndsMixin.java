package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import spdcoop.api.Players;
import spdcoop.realtime.Owners;

/** A duel is won by the duelist who asked for it, also if a friend strikes the last blow. */
@Mixin(Challenge.DuelParticipant.class)
abstract class DuelEndsMixin extends Buff {
	@WrapMethod(method = "detach")
	private void spdcoop$ends(Operation<Void> rules) {
		Hero duelist = Owners.of(this);
		if (duelist == null || duelist == Dungeon.hero) rules.call();
		else Players.as.accept(duelist, rules::call);
	}
}
