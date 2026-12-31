package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.api.Trinities;

/** A form that has something assigned can be used with an empty tome, since the armor pays for that. */
@Mixin(HolyTome.class)
abstract class TrinityChargeMixin {
	@Inject(method = "canCast", at = @At("HEAD"), cancellable = true)
	private void spdcoop$armorPays(Hero hero, ClericSpell spell, CallbackInfoReturnable<Boolean> cir) {
		HolyTome self = (HolyTome) (Object) this;
		if (Trinities.free(hero, spell)) cir.setReturnValue((self.isEquipped(hero) || Dungeon.hero.hasTalent(Talent.LIGHT_READING) && hero.belongings.contains(self)) && hero.buff(MagicImmune.class) == null && spell.canCast(hero));
	}
}
