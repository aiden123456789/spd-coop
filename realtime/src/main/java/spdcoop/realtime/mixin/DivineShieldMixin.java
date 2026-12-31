package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.AscendedForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.DivineIntervention;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.HolyShare;
import spdcoop.realtime.Owners;
import spdcoop.realtime.RealTime;

/** The shield of divine intervention lasts as long as the cleric who gave it is ascended. The game asks that of the hero whose turn it is, who may be the one shielded. */
@Mixin(DivineIntervention.DivineShield.class)
abstract class DivineShieldMixin extends ShieldBuff {
	/** A window only knows its own hero, and the host takes the shield away in time. */
	@Unique
	private boolean spdcoop$lasts() {
		if (RealTime.replica != null) return true;
		Hero cleric = Owners.of(this);
		return cleric != null && cleric.isAlive() && cleric.buff(AscendedForm.AscendBuff.class) != null;
	}

	@Inject(method = "act", at = @At("HEAD"), cancellable = true)
	private void spdcoop$act(CallbackInfoReturnable<Boolean> cir) {
		if (!HolyShare.together()) return;
		if (!spdcoop$lasts()) detach();
		spend(TICK);
		cir.setReturnValue(true);
	}

	@Inject(method = "shielding", at = @At("HEAD"), cancellable = true)
	private void spdcoop$shielding(CallbackInfoReturnable<Integer> cir) { if (HolyShare.together()) cir.setReturnValue(spdcoop$lasts() ? super.shielding() : 0); }
}
