package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.DoubleMark;
import spdcoop.realtime.RealTime;

@Mixin(DeathMark.class)
abstract class DoubleMarkMixin extends ArmorAbility {
	@Shadow protected abstract void activate(ClassArmor armor, Hero hero, Integer target);

	/** The game has just set a mark and offers a cheaper one. Setting that one takes the offer away. */
	@Inject(method = "activate", at = @At("TAIL"))
	private void spdcoop$second(ClassArmor armor, Hero hero, Integer target, CallbackInfo ci) {
		if (!RealTime.active() || hero.buff(DeathMark.DoubleMarkTracker.class) == null) return;
		Mob next = DoubleMark.next(hero);
		if (next != null && armor.charge >= chargeUse(hero)) activate(armor, hero, next.pos);
		else hero.buff(DeathMark.DoubleMarkTracker.class).detach();
	}
}
