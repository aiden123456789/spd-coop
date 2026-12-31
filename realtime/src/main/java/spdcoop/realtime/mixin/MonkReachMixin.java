package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.api.StepAim;
import spdcoop.realtime.Readied;
import spdcoop.api.Range;

/** A monk's kick is held ready for whoever comes into reach. A dash is aimed like a Smoke Bomb. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndMonkAbilities$1")
abstract class MonkReachMixin {
	@Shadow @Final MonkEnergy.MonkAbility val$abil;

	@WrapOperation(method = "onClick", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private void spdcoop$reach(CellSelector.Listener l, Operation<Void> rules) {
		if (val$abil instanceof MonkEnergy.MonkAbility.Dash) rules.call(StepAim.askLine(l, Buff.affect(Dungeon.hero, MonkEnergy.class).abilitiesEmpowered(Dungeon.hero) ? 8 : 4));
		else if (!Readied.ready(Dungeon.hero, val$abil, l)) rules.call(Range.ask(l, Range.reach()));
	}
}
