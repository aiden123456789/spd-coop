package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding;
import java.util.HashSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.Owners;

/** How many wards a wand can keep does not count those of the others. */
@Mixin(WandOfWarding.class)
abstract class OwnWardsMixin {
	@Redirect(method = "tryToZap", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;chars()Ljava/util/HashSet;"))
	private HashSet<Char> spdcoop$mine() { return Owners.mine(com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars()); }
}
