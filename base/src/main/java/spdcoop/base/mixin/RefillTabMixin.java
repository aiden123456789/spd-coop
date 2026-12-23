package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.watabou.noosa.ui.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.base.Refill;
import spdcoop.base.ui.Rows;

/** Whether empty quickslots are refilled, below what else there is about them. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings$UITab", priority = 1050)
abstract class RefillTabMixin extends Component {
	@Unique private CheckBox spdcoop$refill;

	@Inject(method = "createChildren", at = @At("TAIL"))
	private void spdcoop$box(CallbackInfo ci) {
		add(spdcoop$refill = new CheckBox("Refill Quick Slots From Bag") {
			@Override
			protected void onClick() {
				super.onClick();
				Refill.on(checked());
			}
		});
		spdcoop$refill.checked(Refill.on());
	}

	@Inject(method = "layout", at = @At("TAIL"))
	private void spdcoop$place(CallbackInfo ci) { height = new Rows(width).space(height).row(spdcoop$refill).bottom(); }
}
