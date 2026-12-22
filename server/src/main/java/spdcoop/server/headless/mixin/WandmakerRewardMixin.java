package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndWandmaker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.headless.Stage;

/** The wandmaker's window hands one reward to whoever presses first and the rest of the run gets
 *  nothing. In a run every hero takes their own wand from their own window, and a window left
 *  over from before the last hand-out cannot give the same wand away twice. Solo play stays as
 *  the game had it. */
@Mixin(WndWandmaker.class)
abstract class WandmakerRewardMixin {

	/** Takes the choice over: the window closes and the server decides who gets what. */
	@Inject(method = "selectReward", at = @At("HEAD"), cancellable = true)
	private void spdcoop$perHeroReward(Item reward, CallbackInfo ci) {
		if (Stage.rewards == null) return;
		ci.cancel();
		((Window) (Object) this).hide();
		Stage.rewards.serve(Dungeon.hero, reward);
	}
}