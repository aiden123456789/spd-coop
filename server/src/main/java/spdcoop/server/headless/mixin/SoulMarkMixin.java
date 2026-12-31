package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.api.Players;
import spdcoop.realtime.Owners;
import spdcoop.server.SoulMarks;

/** A soul mark works for the warlock who set it. A friend's blow is like an ally's, and wraiths rise for the warlock whoever kills. */
@Mixin(Mob.class)
abstract class SoulMarkMixin {
	@Unique private Hero spdcoop$warlock;

	@Redirect(method = "defenseProc", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/mobs/Mob;buff(Ljava/lang/Class;)Lcom/shatteredpixel/shatteredpixeldungeon/actors/buffs/Buff;"))
	private Buff spdcoop$struck(Mob self, Class<? extends Buff> what, Char by, int damage) {
		Buff mark = self.buff(what);
		return what == SoulMark.class && SoulMarks.struck(self, mark, by, damage) ? null : mark;
	}

	@Inject(method = "die", at = @At("HEAD"))
	private void spdcoop$dies(Object cause, CallbackInfo ci) { spdcoop$warlock = Owners.of(((Mob) (Object) this).buff(SoulMark.class)); }

	@WrapOperation(method = "die", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;pointsInTalent(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Talent;)I"))
	private int spdcoop$minions(Hero h, Talent t, Operation<Integer> rules) { return rules.call(t == Talent.NECROMANCERS_MINIONS && spdcoop$warlock != null ? spdcoop$warlock : h, t); }

	@WrapOperation(method = "die", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/buffs/Buff;affect(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;Ljava/lang/Class;)Lcom/shatteredpixel/shatteredpixeldungeon/actors/buffs/Buff;"))
	private Buff spdcoop$rises(Char c, Class<? extends Buff> what, Operation<Buff> rules) {
		if (what != Corruption.class || spdcoop$warlock == null) return rules.call(c, what);
		Buff[] is = new Buff[1];
		Players.as.accept(spdcoop$warlock, () -> is[0] = rules.call(c, what));
		return is[0];
	}
}
