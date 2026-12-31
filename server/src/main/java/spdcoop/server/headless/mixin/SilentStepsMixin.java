package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdcoop.realtime.Owners;

/** Silent Steps lets a rogue and their clone pass a sleeper, and not whoever is with them. The game asks the hero nearest to the sleeper. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob$Sleeping")
abstract class SilentStepsMixin {
	/** Whom the creature listens for at the moment. */
	@Unique private Char spdcoop$heard;

	@ModifyArg(method = "act", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/mobs/Mob$Sleeping;detectionChance(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;)F"), index = 0)
	private Char spdcoop$hears(Char c) { return spdcoop$heard = c; }

	@Unique
	private Hero spdcoop$who(Hero nearest) {
		Hero h = spdcoop$heard == null ? null : Owners.behind(spdcoop$heard);
		return h != null ? h : nearest;
	}

	@WrapOperation(method = "act", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;hasTalent(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Talent;)Z"))
	private boolean spdcoop$silent(Hero h, Talent t, Operation<Boolean> rules) { return rules.call(spdcoop$who(h), t); }

	@WrapOperation(method = "act", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;pointsInTalent(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Talent;)I"))
	private int spdcoop$points(Hero h, Talent t, Operation<Integer> rules) { return rules.call(spdcoop$who(h), t); }
}
