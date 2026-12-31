package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import spdcoop.server.headless.Stage;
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

	/** With nobody else about, she can use all the room there is. */
	@Redirect(method = "act", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/levels/Level;distance(II)I"))
	private int spdcoop$near(Level level, int a, int b) { return Stage.apart ? 0 : level.distance(a, b); }
}
