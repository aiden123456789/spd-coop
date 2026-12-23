package spdcoop.soundtrack.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.audio.Sample;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.soundtrack.Soundtrack;

/** Gives the menu's buttons their own sound. */
@Mixin(Sample.class)
abstract class SampleMixin {
	@Shadow private boolean enabled;
	@Shadow private float globalVolume;

	@Inject(method = "play(Ljava/lang/Object;FFF)J", at = @At("HEAD"), cancellable = true)
	private void spdcoop$press(Object id, float left, float right, float pitch, CallbackInfoReturnable<Long> cir) {
		if (enabled && Assets.Sounds.CLICK.equals(id) && Soundtrack.press(globalVolume)) cir.setReturnValue(-1L);
	}
}
