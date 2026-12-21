package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.NinePatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.controller.WindowNav;

/** Every window gets highlight movement. Added after the window's own key handler, so it hears keys first. */
@Mixin(Window.class)
abstract class WindowNavMixin {
	@Unique private WindowNav spdcoop$nav;

	@Inject(method = "<init>(IILcom/watabou/noosa/NinePatch;)V", at = @At("TAIL"))
	private void spdcoop$attach(int width, int height, NinePatch chrome, CallbackInfo ci) {
		spdcoop$nav = new WindowNav((Window) (Object) this);
		KeyEvent.addKeyListener(spdcoop$nav);
	}

	@Inject(method = "destroy", at = @At("HEAD"))
	private void spdcoop$detach(CallbackInfo ci) {
		if (spdcoop$nav != null) KeyEvent.removeKeyListener(spdcoop$nav);
		spdcoop$nav = null;
	}
}
