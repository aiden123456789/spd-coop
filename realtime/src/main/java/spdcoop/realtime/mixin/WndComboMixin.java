package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCombo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.ui.WndAbilitySlot;

/** The moves of a combo can go into quickslots, charged or not. */
@Mixin(WndCombo.class)
abstract class WndComboMixin extends Window {
	@Inject(method = "<init>", at = @At("TAIL"))
	private void spdcoop$slots(Combo combo, CallbackInfo ci) {
		Window self = this;
		RedButton b = new RedButton("Put A Move In A Quickslot", 7) {
			@Override
			protected void onClick() {
				self.hide();
				WndAbilitySlot.which();
			}
		};
		b.setRect(0, height, width, 16);
		add(b);
		resize(width, (int) b.bottom());
	}
}
