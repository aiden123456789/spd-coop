package spdcoop.controller.mixin;

import com.watabou.noosa.ui.Cursor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.controller.MousePointer;

/** The game's picture for the pointer has changed, so it is hidden again if need be. */
@Mixin(Cursor.class)
abstract class PointerSetMixin {
	@Inject(method = "setCustomCursor", at = @At(value = "INVOKE", target = "Lcom/badlogic/gdx/Graphics;setCursor(Lcom/badlogic/gdx/graphics/Cursor;)V", shift = At.Shift.AFTER))
	private static void spdcoop$set(Cursor.Type type, int zoom, CallbackInfo ci) { MousePointer.replaced(); }
}
