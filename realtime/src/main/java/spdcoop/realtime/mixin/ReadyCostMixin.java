package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Readied;
import spdcoop.realtime.RealTime;

/** An ability that is held ready costs its charge when it is readied, and nothing when the blow lands. */
@Mixin(MeleeWeapon.class)
abstract class ReadyCostMixin {
	@WrapOperation(method = "beforeAbilityUsed", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/items/weapon/melee/MeleeWeapon;abilityChargeUse(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;)F"))
	private float spdcoop$paid(MeleeWeapon self, Hero hero, Char target, Operation<Float> rules) {
		float use = rules.call(self, hero, target);
		return RealTime.active() ? Readied.cost(hero, self, use) : use;
	}

	/** Before the original looks for another charge, which may be missing now. */
	@Inject(method = "execute", at = @At("HEAD"), cancellable = true)
	private void spdcoop$already(Hero hero, String action, CallbackInfo ci) {
		MeleeWeapon self = (MeleeWeapon) (Object) this;
		if (!RealTime.active() || !MeleeWeapon.AC_ABILITY.equals(action) || !Readied.holds(hero, self)) return;
		GLog.i(Messages.titleCase(Messages.get(self, "ability_name")) + " is readied already.");
		ci.cancel();
	}
}
