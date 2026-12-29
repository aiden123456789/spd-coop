package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.PowerOfMany;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** "Choose an ally or location" does not say what the location is for. */
@Mixin(PowerOfMany.class)
abstract class PowerPromptMixin {
	@Inject(method = "targetingPrompt", at = @At("RETURN"), cancellable = true)
	private void spdcoop$say(CallbackInfoReturnable<String> cir) {
		if (Messages.get(PowerOfMany.class, "prompt_default").equals(cir.getReturnValue())) cir.setReturnValue("Choose an ally, or an empty tile to summon one");
	}
}
