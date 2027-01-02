package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdcoop.api.Range;
import spdcoop.api.StepAim;

/** The place for a Smoke Bomb is picked by walking there while time stands still, and that for a Feint by the next step. */
@Mixin(ArmorAbility.class)
abstract class StepAimMixin {
	@ModifyArg(method = "use", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private CellSelector.Listener spdcoop$walk(CellSelector.Listener l) {
		return (Object) this instanceof SmokeBomb ? StepAim.ask(l, 6, true) : (Object) this instanceof Feint ? StepAim.askBeside(l)
				: (Object) this instanceof Challenge ? Range.ask(l, Range.tiles(5 + (Dungeon.hero.hasTalent(Talent.CLOSE_THE_GAP) ? 1 + Dungeon.hero.pointsInTalent(Talent.CLOSE_THE_GAP) : 0)))
				: (Object) this instanceof DeathMark ? Range.ask(l, Range.unmarked()) : l;
	}
}
