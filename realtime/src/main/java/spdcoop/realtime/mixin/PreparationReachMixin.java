package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdcoop.api.Range;

/** The same for an assassin, who blinks to a tile beside the enemy. */
@Mixin(Preparation.class)
abstract class PreparationReachMixin {
	@Shadow private int turnsInvis;

	@ModifyArg(method = "doAction", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private CellSelector.Listener spdcoop$reach(CellSelector.Listener l) { return Range.ask(l, Range.tiles(1 + Preparation.AttackLevel.getLvl(turnsInvis).blinkDistance())); }
}
