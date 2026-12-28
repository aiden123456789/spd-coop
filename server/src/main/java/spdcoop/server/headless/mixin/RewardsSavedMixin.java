package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.watabou.utils.Bundle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.QuestRewards;

/** Who has had which reward is saved, read and forgotten with the quests. The Wandmaker's stands for all of them. */
@Mixin(Wandmaker.Quest.class)
abstract class RewardsSavedMixin {
	@Inject(method = "reset", at = @At("TAIL"))
	private static void spdcoop$forget(CallbackInfo ci) { QuestRewards.forget(); }

	@Inject(method = "storeInBundle", at = @At("TAIL"))
	private static void spdcoop$store(Bundle bundle, CallbackInfo ci) { QuestRewards.store(bundle); }

	@Inject(method = "restoreFromBundle", at = @At("TAIL"))
	private static void spdcoop$restore(Bundle bundle, CallbackInfo ci) { QuestRewards.restore(bundle); }
}
