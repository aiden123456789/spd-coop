package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Image;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.controller.PaneFrame;

/** In the inventory and on the quickslots the corners round a slot take the place of the cursor, which would cover the item. */
@Mixin(PixelScene.class)
abstract class CursorMixin {
	@Redirect(method = "draw", at = @At(value = "INVOKE", target = "Lcom/watabou/noosa/Image;draw()V"))
	private void spdcoop$cursor(Image cursor) { if (!PaneFrame.hidesCursor()) cursor.draw(); }
}
