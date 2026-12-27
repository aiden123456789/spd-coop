package spdcoop.base.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.base.ui.UiScale;

/** The player may choose every size there is room for. What is taken when they have not chosen stays the game's. */
@Mixin(PixelScene.class)
abstract class UiRoomMixin {
	/** The second time it is read: whether the chosen size is too large. */
	@ModifyExpressionValue(method = "create", at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/PixelScene;maxDefaultZoom:I", opcode = 178, ordinal = 1))
	private int spdcoop$room(int most) { return UiScale.most(); }
}
