package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.server.headless.Stage;

/** Whom the Wandmaker owes a wand, or has given one, does not have to bring him anything: see {@code QuestRewards}. */
@Mixin(Wandmaker.class)
abstract class WandmakerPaidMixin {
	@Inject(method = "interact", at = @At("HEAD"), cancellable = true)
	private void spdcoop$paid(Char c, CallbackInfoReturnable<Boolean> cir) {
		if (Stage.rewards != null && c == Dungeon.hero && Stage.rewards.wandmaker(Dungeon.hero)) cir.setReturnValue(true);
	}
}
