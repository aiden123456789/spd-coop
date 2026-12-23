package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.ui.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Words on tabs are in the middle of what can be seen of the tab, like the pictures of {@link IconTabMixin}. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndTabbed$LabeledTab")
abstract class LabeledTabMixin extends Component {
	@Unique private static final float COVERED = 5, FRAME = 5;

	@Shadow private RenderedTextBlock btLabel;

	@Inject(method = "layout", at = @At("TAIL"))
	private void spdcoop$middle(CallbackInfo ci) {
		if (((TabAccess) this).spdcoop$selected()) return;
		btLabel.setPos(btLabel.left(), y + COVERED + (height - COVERED - FRAME - btLabel.height()) / 2);
		PixelScene.align(btLabel);
	}
}
