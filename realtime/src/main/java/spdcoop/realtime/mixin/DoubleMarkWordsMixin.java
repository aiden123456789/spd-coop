package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.DoubleMark;

/** The talent says what it does here. */
@Mixin(Talent.class)
abstract class DoubleMarkWordsMixin {
	@Inject(method = "desc(Z)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
	private void spdcoop$words(boolean metamorphed, CallbackInfoReturnable<String> cir) { if ((Object) this == Talent.DOUBLE_MARK) cir.setReturnValue(DoubleMark.WORDS); }
}
