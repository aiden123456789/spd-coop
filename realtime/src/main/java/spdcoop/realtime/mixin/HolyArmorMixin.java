package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWard;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.HolyShare;

/** The same for a lent holy ward and the glyph. */
@Mixin(Armor.class)
abstract class HolyArmorMixin {
	@Redirect(method = "proc", at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;subClass:Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/HeroSubClass;", opcode = Opcodes.GETFIELD, ordinal = 0))
	private HeroSubClass spdcoop$stays(Hero h) { return HolyShare.keeps(h, HolyWard.HolyArmBuff.class); }

	@Redirect(method = "proc", at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;subClass:Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/HeroSubClass;", opcode = Opcodes.GETFIELD, ordinal = 1))
	private HeroSubClass spdcoop$strength(Hero h) { return HolyShare.strength(h, HolyWard.HolyArmBuff.class); }

	@Redirect(method = "proc", at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;subClass:Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/HeroSubClass;", opcode = Opcodes.GETFIELD, ordinal = 2))
	private HeroSubClass spdcoop$aura(Hero h) { return HolyShare.strength(h, HolyWard.HolyArmBuff.class); }

	@Redirect(method = {"hasGlyph", "name", "info", "glowing"}, at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;subClass:Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/HeroSubClass;", opcode = Opcodes.GETFIELD))
	private HeroSubClass spdcoop$shown(Hero h) { return HolyShare.keeps(h, HolyWard.HolyArmBuff.class); }
}
