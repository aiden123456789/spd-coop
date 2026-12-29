package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.headless.Stage;

/** The blacksmith's quest ends when somebody leaves the mine, and pays for what that hero carries. In a run it ends with the last one, and pays for what all of them dug up. */
@Mixin(Blacksmith.Quest.class)
abstract class MineEndsMixin {
	@Inject(method = "complete", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$last(CallbackInfo ci) { if (Stage.rewards != null && !Stage.rewards.leavesMine(Dungeon.hero)) ci.cancel(); }

	@Inject(method = "complete", at = @At("TAIL"))
	private static void spdcoop$mined(CallbackInfo ci) { if (Stage.rewards != null) Stage.rewards.mined(Dungeon.hero); }
}
