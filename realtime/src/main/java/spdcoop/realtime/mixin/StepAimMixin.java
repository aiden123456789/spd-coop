package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.api.StepAim;

/** The place for a Smoke Bomb is picked by walking there while time stands still, and that for a Feint by the next step. */
@Mixin(ArmorAbility.class)
abstract class StepAimMixin {
	@ModifyArg(method = "use", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private CellSelector.Listener spdcoop$walk(CellSelector.Listener l) {
		return (Object) this instanceof SmokeBomb ? StepAim.ask(l, 0, true) : (Object) this instanceof Feint ? StepAim.askBeside(l) : l;
	}

	@Inject(method = "desc", at = @At("RETURN"), cancellable = true)
	private void spdcoop$words(CallbackInfoReturnable<String> cir) {
		if ((Object) this instanceof SmokeBomb) cir.setReturnValue(cir.getReturnValue().replace("blinks up to 6 tiles away.",
				"blinks to any place in view. Time stands still while you pick it: walk there and use the ability again, or click the place."));
	}
}
