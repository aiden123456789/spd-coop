package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdcoop.api.StepAim;

/** A duelist's Sneak is aimed as a Smoke Bomb is, but only as far as the weapon says. */
@Mixin(MeleeWeapon.class)
abstract class SneakAimMixin {
	@ModifyArg(method = "execute", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private CellSelector.Listener spdcoop$walk(CellSelector.Listener l) {
		int steps = StepAim.steps((MeleeWeapon) (Object) this);
		return steps > 0 ? StepAim.ask(l, steps, false) : l;
	}
}
