package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.api.Range;
import spdcoop.realtime.Readied;

/** A move of a combo is held ready for the next attack. With the talent that makes it leap it is aimed, and locks on to nobody it cannot reach. */
@Mixin(Combo.class)
abstract class ComboReachMixin {
	@Shadow private static Combo.ComboMove moveBeingUsed;

	@WrapOperation(method = "useMove", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private void spdcoop$reach(CellSelector.Listener l, Operation<Void> rules) {
		Combo self = (Combo) (Object) this;
		if (!Readied.ready(Dungeon.hero, self, moveBeingUsed, l)) rules.call(Range.ask(l, Range.of(self, Dungeon.hero)));
	}
}
