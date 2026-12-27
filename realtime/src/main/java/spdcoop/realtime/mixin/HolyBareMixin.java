package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWard;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.HolyShare;

/** Bare hands and no armor. */
@Mixin(Hero.class)
abstract class HolyBareMixin {
	@Redirect(method = "attackProc", at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;subClass:Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/HeroSubClass;", opcode = Opcodes.GETFIELD, ordinal = 0))
	private HeroSubClass spdcoop$hands(Hero h) { return HolyShare.strength(h, HolyWeapon.HolyWepBuff.class); }

	@Redirect(method = "defenseProc", at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;subClass:Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/HeroSubClass;", opcode = Opcodes.GETFIELD, ordinal = 1))
	private HeroSubClass spdcoop$skin(Hero h) { return HolyShare.strength(h, HolyWard.HolyArmBuff.class); }
}
