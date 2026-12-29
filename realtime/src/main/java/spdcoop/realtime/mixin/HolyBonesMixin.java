package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.HolyShare;

/** The ward counts against exploding bones. */
@Mixin(Skeleton.class)
abstract class HolyBonesMixin {
	@Redirect(method = "die", at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;subClass:Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/HeroSubClass;", opcode = Opcodes.GETFIELD))
	private HeroSubClass spdcoop$strength(Hero h) { return HolyShare.strength(h, HolyWard.HolyArmBuff.class); }
}
