package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.HolyShare;

/** What the cleric has learnt about guiding light counts for whoever uses the light. */
@Mixin(Char.class)
abstract class LitStrikeMixin {
	@Unique private static final String ATTACK = "attack(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;FFF)Z";

	@Redirect(method = ATTACK, at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/spells/GuidingLight$Illuminated;detach()V"))
	private void spdcoop$used(GuidingLight.Illuminated light) { HolyShare.struck((Char) (Object) this, light); }

	@Redirect(method = ATTACK, at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;hasTalent(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Talent;)Z"))
	private boolean spdcoop$learnt(Hero h, Talent t) { return t == Talent.SEARING_LIGHT ? HolyShare.searing(h.pointsInTalent(t)) > 0 : h.hasTalent(t); }

	@Redirect(method = ATTACK, at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;pointsInTalent(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Talent;)I"))
	private int spdcoop$points(Hero h, Talent t) { return t == Talent.SEARING_LIGHT ? HolyShare.searing(h.pointsInTalent(t)) : h.pointsInTalent(t); }
}
