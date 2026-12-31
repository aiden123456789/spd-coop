package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.api.Range;
import spdcoop.api.StepAim;
import spdcoop.realtime.Readied;

/** A duelist's Sneak is aimed as a Smoke Bomb is, but only as far as the weapon says. Any other ability locks on to nobody out of reach, and those that need a gap can wait for somebody. */
@Mixin(MeleeWeapon.class)
abstract class SneakAimMixin {
	@WrapOperation(method = "execute", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private void spdcoop$aim(CellSelector.Listener l, Operation<Void> rules) {
		MeleeWeapon self = (MeleeWeapon) (Object) this;
		int steps = StepAim.steps(self);
		if (steps > 0) rules.call(StepAim.ask(l, steps, false));
		else if (!Readied.ready(Dungeon.hero, self, l)) rules.call(Range.ask(l, Range.of(Dungeon.hero, self)));
	}
}
