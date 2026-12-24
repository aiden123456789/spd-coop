package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AssassinsBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dirk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.SoundCue;

/** A sneak attack with a dagger, or with one of the two better daggers. */
@Mixin(Mob.class)
abstract class SneakCueMixin {
	@Inject(method = "defenseProc", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/Badges;validateRogueUnlock()V"))
	private void spdcoop$cue(Char enemy, int damage, CallbackInfoReturnable<Integer> cir) {
		if (!(enemy instanceof Hero h)) return;
		KindOfWeapon w = h.belongings.attackingWeapon();
		if (w instanceof Dagger || w instanceof Dirk || w instanceof AssassinsBlade) SoundCue.play(SoundCue.SNEAK);
	}
}
