package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every hero can be picked from the start. Their badges are still there to earn. */
@Mixin(HeroClass.class)
abstract class HeroClassMixin {
	@Inject(method = "isUnlocked", at = @At("HEAD"), cancellable = true)
	private void spdcoop$always(CallbackInfoReturnable<Boolean> cir) { cir.setReturnValue(true); }
}
