package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.HolyShare;

/** And everybody's artifacts set off a priest's light. */
@Mixin(Artifact.class)
abstract class LitArtifactMixin {
	@Inject(method = "artifactProc", at = @At("HEAD"))
	private static void spdcoop$touched(Char target, int level, int charges, CallbackInfo ci) { HolyShare.touched(target); }
}
