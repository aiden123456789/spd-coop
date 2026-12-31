package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb;
import java.util.HashSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.Owners;

/** A smoke bomb takes away the log of the rogue who throws it, and no other's. */
@Mixin(SmokeBomb.class)
abstract class OwnLogMixin {
	@Redirect(method = "activate", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;chars()Ljava/util/HashSet;"))
	private HashSet<Char> spdcoop$mine() { return Owners.mine(com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars()); }
}
