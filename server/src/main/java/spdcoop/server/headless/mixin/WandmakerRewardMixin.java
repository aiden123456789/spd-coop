package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSadGhost;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndWandmaker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.headless.Stage;

/** The windows of the Wandmaker and the Ghost hand one reward to whoever presses first. In a run every hero gets one: see {@code QuestRewards}. */
@Mixin({WndWandmaker.class, WndSadGhost.class})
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
