package spdcoop.soundtrack.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.watabou.noosa.ui.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.soundtrack.SoundtrackBox;

/** Adds "Better Soundtrack" below the settings Audio tab's own rows. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings$AudioTab")
abstract class AudioTabMixin extends Component {
	@Unique private CheckBox spdcoop$box;

	@Inject(method = "createChildren", at = @At("TAIL"))
	private void spdcoop$build(CallbackInfo ci) { add(spdcoop$box = new SoundtrackBox()); }

	@Inject(method = "layout", at = @At("TAIL"))
	private void spdcoop$place(CallbackInfo ci) {
		spdcoop$box.setRect(0, height + 1, width, 16);
		height = spdcoop$box.bottom();
	}
}
