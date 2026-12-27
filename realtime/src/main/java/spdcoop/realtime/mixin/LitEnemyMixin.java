package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.HolyShare;

/** Whoever strikes an enemy that a cleric has lit hits it, and not only the cleric. The rule about heavy weapons stays. */
@Mixin(Mob.class)
abstract class LitEnemyMixin {
	@Redirect(method = "defenseSkill", at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;heroClass:Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/HeroClass;", opcode = Opcodes.GETFIELD))
	private HeroClass spdcoop$anyone(Hero whose) {
		GuidingLight.Illuminated light = ((Char) (Object) this).buff(GuidingLight.Illuminated.class);
		return light != null && ((HolyShare.Lit) light).spdcoop$byCleric() ? HeroClass.CLERIC : whose.heroClass;
	}
}
