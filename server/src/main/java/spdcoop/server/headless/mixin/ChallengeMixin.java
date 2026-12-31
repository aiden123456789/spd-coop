package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.headless.Stage;

/** A duel takes the two of them away from the floor, so nobody there has to be frozen for it. */
@Mixin(Challenge.class)
abstract class ChallengeMixin {
	@Redirect(method = "activate", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;delayChar(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;F)V"))
	private void spdcoop$goOn(Char c, float time) { if (Stage.duel == null) Actor.delayChar(c, time); }

	@Redirect(method = "activate", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/buffs/Buff;affect(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;Ljava/lang/Class;F)Lcom/shatteredpixel/shatteredpixeldungeon/actors/buffs/FlavourBuff;"))
	private FlavourBuff spdcoop$unfrozen(Char c, Class<? extends FlavourBuff> what, float time) { return Stage.duel == null ? Buff.affect(c, what, time) : null; }

	@Inject(method = "activate", at = @At("TAIL"))
	private void spdcoop$away(ClassArmor armor, Hero hero, Integer target, CallbackInfo ci) {
		if (Stage.duel != null && Actor.findChar(target) instanceof Mob foe && foe.buff(Challenge.DuelParticipant.class) != null) Stage.duel.accept(hero, foe);
	}
}
