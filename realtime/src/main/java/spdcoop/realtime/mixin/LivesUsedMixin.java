package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.watabou.utils.Bundle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Lives;

/** The extra lives that are used up belong to the saved game. */
@Mixin(Statistics.class)
abstract class LivesUsedMixin {
	@Inject(method = "reset", at = @At("TAIL"))
	private static void spdcoop$anew(CallbackInfo ci) { Lives.used = 0; }

	@Inject(method = "storeInBundle", at = @At("TAIL"))
	private static void spdcoop$save(Bundle bundle, CallbackInfo ci) { bundle.put(Lives.USED, Lives.used); }

	@Inject(method = "restoreFromBundle", at = @At("TAIL"))
	private static void spdcoop$load(Bundle bundle, CallbackInfo ci) { Lives.used = bundle.getInt(Lives.USED); }
}
