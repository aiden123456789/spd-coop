package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.server.headless.Stage;

/** The blacksmith owes every hero as much as the one who went to the mine. What they then press goes the same way, in {@code Questions}. */
@Mixin(Blacksmith.class)
abstract class SmithAccountMixin {
	@Inject(method = "interact", at = @At("HEAD"))
	private void spdcoop$enter(Char c, CallbackInfoReturnable<Boolean> cir) {
		if (Stage.rewards != null && c == Dungeon.hero) Stage.rewards.enter(Dungeon.hero);
	}

	@Inject(method = "interact", at = @At("RETURN"))
	private void spdcoop$leave(Char c, CallbackInfoReturnable<Boolean> cir) {
		if (Stage.rewards != null) Stage.rewards.leave();
	}
}
