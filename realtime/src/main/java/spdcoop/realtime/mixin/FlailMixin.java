package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Flail;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A flail is set spinning once, and goes on by itself ({@link FlailSpinMixin}). In the original each of its spins is a press of its own. */
@Mixin(Flail.class)
abstract class FlailMixin {
	@Inject(method = "duelistAbility", at = @At("HEAD"), cancellable = true)
	private void spdcoop$spins(Hero hero, Integer target, CallbackInfo ci) {
		Flail.SpinAbilityTracker spin = hero.buff(Flail.SpinAbilityTracker.class);
		if (spin == null) return;
		GLog.i(spin.spins < 3 ? "Your flail is still spinning up." : "Your flail is at full power. Hit somebody with it!");
		ci.cancel();
	}

	/** The next spin comes after a turn. */
	@ModifyConstant(method = "duelistAbility", constant = @Constant(floatValue = 3f))
	private float spdcoop$turn(float three) { return 1; }
}
