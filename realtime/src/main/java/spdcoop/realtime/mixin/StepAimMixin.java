package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.api.Range;
import spdcoop.api.StepAim;
import spdcoop.realtime.RealTime;

/** The place for a Smoke Bomb is picked by walking there while time stands still, and that for a Feint by the next step. */
@Mixin(ArmorAbility.class)
abstract class StepAimMixin {
	@Shadow protected float baseChargeUse;

	@ModifyArg(method = "use", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private CellSelector.Listener spdcoop$walk(CellSelector.Listener l) {
		return (Object) this instanceof SmokeBomb ? StepAim.ask(l, 6, true) : (Object) this instanceof Feint ? StepAim.askBeside(l)
				: (Object) this instanceof Challenge ? Range.ask(l, Range.tiles(5 + (Dungeon.hero.hasTalent(Talent.CLOSE_THE_GAP) ? 1 + Dungeon.hero.pointsInTalent(Talent.CLOSE_THE_GAP) : 0)))
				: (Object) this instanceof DeathMark ? Range.ask(l, Range.unmarked()) : l;
	}

	@Inject(method = "desc", at = @At("RETURN"), cancellable = true)
	private void spdcoop$words(CallbackInfoReturnable<String> cir) {
		if ((Object) this instanceof SmokeBomb) cir.setReturnValue(cir.getReturnValue().replace("blinks up to 6 tiles away.",
				"blinks up to 6 tiles away. Time stands still while you pick it: walk there and use the ability again, or click the place."));
		if ((Object) this instanceof Challenge && RealTime.replica != null) cir.setReturnValue("The Duelist takes a nearby enemy to a copy of this floor where nobody else is, and fights it alone. Her friends and the other enemies go on without the two of them.\n\n"
				+ "The target must be reachable and within 5 tiles of the Duelist. The duel lasts until 10 turns pass or one of them falls. Then each comes back to the nearest free tile.\n\n"
				+ "Bosses, their minions and whatever cannot move are fought on the spot.\n\n" + Messages.get(this, "cost", (int) baseChargeUse));
	}

	@Inject(method = "shortDesc", at = @At("RETURN"), cancellable = true)
	private void spdcoop$fewWords(CallbackInfoReturnable<String> cir) {
		if ((Object) this instanceof Challenge && RealTime.replica != null) cir.setReturnValue("The Duelist _Challenges_ a nearby enemy and fights it alone, on a copy of the floor where nobody else is.");
	}
}
