package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.server.headless.Stage;

/** The Ghost has one reward for each hero, and none twice. */
@Mixin(Ghost.class)
abstract class GhostPaidMixin {
	@Inject(method = "interact", at = @At("HEAD"), cancellable = true)
	private void spdcoop$had(Char c, CallbackInfoReturnable<Boolean> cir) {
		if (Stage.rewards != null && c == Dungeon.hero && Stage.rewards.ghost(Dungeon.hero)) cir.setReturnValue(true);
	}
}
