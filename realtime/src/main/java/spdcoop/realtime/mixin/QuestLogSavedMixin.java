package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.watabou.utils.Bundle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.QuestLog;

/** What the quest log remembers is saved, read and forgotten with the quests. The Wandmaker's stands for all of them. */
@Mixin(Wandmaker.Quest.class)
abstract class QuestLogSavedMixin {
	@Inject(method = "reset", at = @At("TAIL"))
	private static void spdcoop$forgetLog(CallbackInfo ci) { QuestLog.forget(); }

	@Inject(method = "storeInBundle", at = @At("TAIL"))
	private static void spdcoop$storeLog(Bundle bundle, CallbackInfo ci) { QuestLog.store(bundle); }

	@Inject(method = "restoreFromBundle", at = @At("TAIL"))
	private static void spdcoop$restoreLog(Bundle bundle, CallbackInfo ci) { QuestLog.restore(bundle); }
}
