package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdcoop.api.Range;

/** The armband steals only from who is right beside the hero. */
@Mixin(MasterThievesArmband.class)
abstract class GearReachMixin {
	@ModifyArg(method = "execute", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private CellSelector.Listener spdcoop$reach(CellSelector.Listener l) { return Range.ask(l, Range.tiles(1)); }
}
