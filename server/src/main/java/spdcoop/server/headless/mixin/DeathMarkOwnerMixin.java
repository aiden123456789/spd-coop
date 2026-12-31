package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.api.Players;
import spdcoop.realtime.Owners;

/** What a death mark does when a friend strikes the last blow goes by the talents of the rogue who set it. */
@Mixin(DeathMark.class)
abstract class DeathMarkOwnerMixin {
	@Inject(method = "processFearTheReaper", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$rogue(Char ch, CallbackInfo ci) {
		Hero rogue = Owners.of(ch.buff(DeathMark.DeathMarkTracker.class));
		if (rogue == null || rogue == Dungeon.hero) return;
		Players.as.accept(rogue, () -> DeathMark.processFearTheReaper(ch));
		ci.cancel();
	}
}
