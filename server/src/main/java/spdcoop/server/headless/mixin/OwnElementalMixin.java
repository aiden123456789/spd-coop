package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.SummonElemental;
import java.util.HashSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.Owners;

/** Every hero can have a summoned elemental. In the game the spell calls back the one there is. */
@Mixin(SummonElemental.class)
abstract class OwnElementalMixin {
	@Redirect(method = "onCast", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;chars()Ljava/util/HashSet;"))
	private HashSet<Char> spdcoop$mine() { return Owners.mine(com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars()); }
}
