package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk;
import java.util.HashSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.Owners;

/** Every huntress has a hawk of her own. */
@Mixin(SpiritHawk.class)
abstract class OwnHawkMixin {
	@Redirect(method = "getHawk", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;chars()Ljava/util/HashSet;"))
	private static HashSet<Char> spdcoop$mine() { return Owners.mine(com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars()); }
}
