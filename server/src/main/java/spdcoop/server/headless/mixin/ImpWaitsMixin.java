package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.server.headless.Stage;

/** The Imp stays while somebody still has to go to his vault. He also holds what does not fit into their bag. */
@Mixin(Imp.class)
abstract class ImpWaitsMixin {
	@Redirect(method = "act", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/mobs/npcs/Imp;flee()V"))
	private void spdcoop$stay(Imp imp) { if (Stage.rewards == null || !Stage.rewards.vaultOpen()) imp.flee(); }
}
