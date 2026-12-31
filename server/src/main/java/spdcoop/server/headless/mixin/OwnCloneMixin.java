package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone;
import java.util.HashSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.Owners;

/** Every rogue has a shadow clone of their own. */
@Mixin(ShadowClone.class)
abstract class OwnCloneMixin {
	@Redirect(method = "getShadowAlly", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;chars()Ljava/util/HashSet;"))
	private static HashSet<Char> spdcoop$mine() { return Owners.mine(com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars()); }
}
