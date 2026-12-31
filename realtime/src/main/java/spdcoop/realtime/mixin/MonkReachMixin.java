package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.api.Range;

/** A monk's kick and flurry lock on to nobody out of reach, and a dash, which needs an empty tile, to nobody at all. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndMonkAbilities$1")
abstract class MonkReachMixin {
	@WrapOperation(method = "onClick", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private void spdcoop$reach(CellSelector.Listener l, Operation<Void> rules) {
		rules.call(Range.ask(l, Messages.get(MeleeWeapon.class, "prompt").equals(l.prompt()) ? Range.reach() : Range.tiles(0)));
	}
}
