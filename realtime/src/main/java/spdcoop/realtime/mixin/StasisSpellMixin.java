package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.PowerOfMany;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Stasis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stasis takes an ally off the floor and keeps them in the cleric. That works with creatures. A player would be gone for good, and the game with them. */
@Mixin(Stasis.class)
abstract class StasisSpellMixin {
	@Inject(method = "canCast", at = @At("RETURN"), cancellable = true)
	private void spdcoop$noPlayers(Hero hero, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && hero.buff(Stasis.StasisBuff.class) == null && PowerOfMany.getPoweredAlly() instanceof Hero) cir.setReturnValue(false);
	}
}
