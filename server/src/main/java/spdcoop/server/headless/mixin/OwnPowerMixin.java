package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.PowerOfMany;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import java.util.HashSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Owners;

/** Every cleric has an ally of their own to give power to. */
@Mixin(PowerOfMany.class)
abstract class OwnPowerMixin {
	@Redirect(method = "getPoweredAlly", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;chars()Ljava/util/HashSet;"))
	private static HashSet<Char> spdcoop$mine() { return Owners.powered(Actor.chars()); }

	/** Giving it to the same one again would only make the other cleric's last longer. */
	@Inject(method = "activate", at = @At("HEAD"), cancellable = true)
	private void spdcoop$taken(ClassArmor armor, Hero hero, Integer target, CallbackInfo ci) {
		Char c = target == null || PowerOfMany.getPoweredAlly() != null ? null : Actor.findChar(target);
		if (c == null || !Owners.othersPower(c)) return;
		GLog.w("Another cleric is already giving them power.");
		ci.cancel();
	}
}
