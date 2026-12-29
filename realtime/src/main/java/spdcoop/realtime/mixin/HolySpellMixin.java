package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWard;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.HolyShare;

@Mixin({HolyWeapon.class, HolyWard.class})
abstract class HolySpellMixin {
	@Inject(method = "onCast", at = @At("HEAD"))
	private void spdcoop$own(HolyTome tome, Hero hero, CallbackInfo ci) {
		HolyShare.replace(hero, (Object) this instanceof HolyWeapon ? HolyWeapon.HolyWepBuff.class : HolyWard.HolyArmBuff.class);
	}

	@Inject(method = "desc", at = @At("RETURN"), cancellable = true)
	private void spdcoop$others(CallbackInfoReturnable<String> cir) {
		if (HolyShare.together()) cir.setReturnValue(cir.getReturnValue() + "\n\nOther heroes within " + HolyShare.REACH + " tiles of you have the same effect, and keep their own " + ((Object) this instanceof HolyWeapon ? "enchantments." : "glyphs."));
	}
}
