package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.HolyShare;

/** A lent holy weapon leaves the enchantment alone, and is as strong as that of whoever lends it. */
@Mixin(Weapon.class)
abstract class HolyWeaponMixin {
	@Redirect(method = "proc", at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;subClass:Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/HeroSubClass;", opcode = Opcodes.GETFIELD, ordinal = 0))
	private HeroSubClass spdcoop$stays(Hero h) { return HolyShare.keeps(h, HolyWeapon.HolyWepBuff.class); }

	@Redirect(method = "proc", at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;subClass:Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/HeroSubClass;", opcode = Opcodes.GETFIELD, ordinal = 1))
	private HeroSubClass spdcoop$strength(Hero h) { return HolyShare.strength(h, HolyWeapon.HolyWepBuff.class); }

	@Redirect(method = {"hasEnchant", "name", "glowing"}, at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;subClass:Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/HeroSubClass;", opcode = Opcodes.GETFIELD))
	private HeroSubClass spdcoop$shown(Hero h) { return HolyShare.keeps(h, HolyWeapon.HolyWepBuff.class); }
}
