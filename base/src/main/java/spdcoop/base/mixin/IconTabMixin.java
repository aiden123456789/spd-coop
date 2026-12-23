package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The pictures on tabs are whole and in the middle of what can be seen of the tab. The game cuts off their tops. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndTabbed$IconTab")
abstract class IconTabMixin extends Component {
	/** The window covers this much of a tab that is not selected, and its frame ends this far above the bottom. */
	@Unique private static final float COVERED = 5, FRAME = 5;

	@Shadow protected Image icon;
	@Shadow private RectF defaultFrame;

	@Inject(method = "layout", at = @At("TAIL"))
	private void spdcoop$whole(CallbackInfo ci) {
		if (((TabAccess) this).spdcoop$selected()) return;
		icon.frame(defaultFrame);
		icon.y = y + COVERED + (height - COVERED - FRAME - icon.height) / 2;
		PixelScene.align(icon);
	}
}
