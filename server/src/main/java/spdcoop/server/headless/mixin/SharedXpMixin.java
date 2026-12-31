package spdcoop.server.headless.mixin;

import spdcoop.realtime.RtHero;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.headless.Stage;

/** In a run with others, an enemy slain on a shared floor pays its killer its experience, as in solo
 *  play, and half of it, rounded up, to each other living hero of the floor. Only the experience is
 *  shared: what the kill teaches a ring or feeds a monk stays with the killer. */
@Mixin(Mob.class)
abstract class SharedXpMixin {
	/** What the game paid the killer. */
	@Unique private int spdcoop$paid;

	/** Notes the very number the killer gets. It cannot be worked out afterwards: the kill may have
	 *  raised the killer past the level where this enemy is still worth something. */
	@ModifyArg(method = "destroy", index = 0, at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;earnExp(ILjava/lang/Class;)V"))
	private int spdcoop$note(int exp) {
		spdcoop$paid = exp;
		return exp;
	}

	/** After the killer has been paid. */
	@Inject(method = "destroy", at = @At("RETURN"))
	private void spdcoop$share(CallbackInfo ci) {
		int share = (spdcoop$paid + 1) / 2;
		spdcoop$paid = 0;
		if (share <= 0 || Stage.party == null || Stage.turn == null) return;
		Hero slayer = Dungeon.hero;
		for (Hero other : Stage.sharers.get()) {
			if (other == slayer || !other.isAlive() || ((RtHero) other).spdcoop$afk()) continue;
			Stage.turn.accept(other, () -> other.earnExp(share, getClass()));
		}
	}
}
