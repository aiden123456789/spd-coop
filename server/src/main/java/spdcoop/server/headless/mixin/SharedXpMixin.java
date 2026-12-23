package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.headless.Stage;

/** In a run with others, an enemy slain on a shared floor pays its killer its experience, as in solo
 *  play, and half of it, rounded up, to each other living hero of the floor. Only the experience is
 *  shared: what the kill teaches a ring or feeds a monk stays with the killer. */
@Mixin(Mob.class)
abstract class SharedXpMixin {
	/** After the killer has been paid. What the kill is worth is read again here by the game's own
	 *  rules, so the share is half of what was actually given, however it was made up. */
	@Inject(method = "destroy", at = @At("RETURN"))
	private void spdcoop$share(CallbackInfo ci) {
		if (Stage.party == null || Stage.turn == null) return;
		Mob mob = (Mob) (Object) this;
		if (mob.alignment != Char.Alignment.ENEMY) return;
		Hero slayer = Dungeon.hero;
		if (slayer == null || !slayer.isAlive()) return;
		int exp = slayer.lvl <= mob.maxLvl ? mob.EXP : 0;
		// During ascent an enemy over the killer's level still counts, as it counts for the killer.
		if (slayer.buff(AscensionChallenge.class) != null && exp == 0 && mob.maxLvl > 0 && mob.EXP > 0
				&& slayer.lvl < Hero.MAX_LEVEL) {
			exp = Math.round(10 * mob.spawningWeight());
		}
		if (exp <= 0) return;
		int share = (exp + 1) / 2;
		for (Hero other : Stage.party.get()) {
			if (other == slayer || !other.isAlive()) continue;
			Stage.turn.accept(other, () -> other.earnExp(share, mob.getClass()));
		}
	}
}