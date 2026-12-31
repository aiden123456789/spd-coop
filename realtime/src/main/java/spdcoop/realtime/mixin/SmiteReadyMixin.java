package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Smite;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.TargetedClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.realtime.Readied;

/** A paladin's Smite is held ready for the next enemy who comes into reach. */
@Mixin(TargetedClericSpell.class)
abstract class SmiteReadyMixin {
	@WrapOperation(method = "onCast", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private void spdcoop$hold(CellSelector.Listener l, Operation<Void> rules) {
		if (!((Object) this instanceof Smite smite) || !Readied.ready(Dungeon.hero, smite, Dungeon.hero.belongings.getItem(HolyTome.class), l)) rules.call(l);
	}
}
