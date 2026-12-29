package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.AdrenalineDart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.CleansingDart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.HealingDart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.HolyDart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nobody dodges a dart that a friend throws to help them. */
@Mixin(Char.class)
abstract class KindDartMixin {
	@Inject(method = "hit(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;FZ)Z", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$takes(Char attacker, Char defender, float accuracy, boolean magic, CallbackInfoReturnable<Boolean> cir) {
		if (!(attacker instanceof Hero h) || defender.alignment != Char.Alignment.ALLY || h.belongings.thrownWeapon == null) return;
		Object dart = h.belongings.thrownWeapon;
		if (dart instanceof HealingDart || dart instanceof HolyDart || dart instanceof AdrenalineDart || dart instanceof CleansingDart) cir.setReturnValue(true);
	}
}
