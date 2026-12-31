package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.AscendedForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.DivineIntervention;
import java.util.HashSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.Owners;

/** When a cleric's ascended form ends, the shields they gave end with it, and nobody else's. */
@Mixin(AscendedForm.AscendBuff.class)
abstract class AscendEndsMixin extends Buff {
	@Redirect(method = "act", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;chars()Ljava/util/HashSet;"))
	private HashSet<Char> spdcoop$theirs() {
		HashSet<Char> all = Actor.chars();
		all.removeIf(c -> Owners.id(c.buff(DivineIntervention.DivineShield.class)) != target.id());
		return all;
	}
}
