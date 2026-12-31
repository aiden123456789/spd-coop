package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.api.HeroControls;

/** In a network game the host makes the move. */
@Mixin(Combo.class)
abstract class ComboMoveMixin {
	@Inject(method = "useMove", at = @At("HEAD"), cancellable = true)
	private void spdcoop$ask(Combo.ComboMove move, CallbackInfo ci) { if (HeroControls.get() != null && HeroControls.get().combo(move)) ci.cancel(); }
}
