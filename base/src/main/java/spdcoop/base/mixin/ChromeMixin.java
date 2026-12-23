package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.watabou.noosa.NinePatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.base.ui.TabArt;

/** Tabs have the color of the window they belong to. The game's are a little darker. */
@Mixin(Chrome.class)
abstract class ChromeMixin {
	@Inject(method = "get", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$tab(Chrome.Type type, CallbackInfoReturnable<NinePatch> cir) {
		NinePatch tab = TabArt.tab(type);
		if (tab != null) cir.setReturnValue(tab);
	}
}
