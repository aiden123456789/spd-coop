package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.GameLog;
import com.watabou.noosa.ui.Component;
import java.util.ArrayList;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.ui.FadingLog;

/** The log keeps collecting its messages, and {@link FadingLog} shows them. */
@Mixin(GameLog.class)
abstract class GameLogMixin extends Component {
	@Shadow private static ArrayList<String> textsToAdd;
	@Unique private FadingLog spdcoop$view;

	@Inject(method = "update", at = @At("HEAD"), cancellable = true)
	private void spdcoop$show(CallbackInfo ci) {
		ci.cancel();
		if (spdcoop$view == null) spdcoop$view = new FadingLog(this);
		List<String> fresh;
		synchronized (textsToAdd) {
			fresh = new ArrayList<>(textsToAdd);
			textsToAdd.clear();
		}
		fresh.forEach(spdcoop$view::add);
		spdcoop$view.update();
	}

	@Inject(method = "layout", at = @At("HEAD"), cancellable = true)
	private void spdcoop$place(CallbackInfo ci) { ci.cancel(); }

	@Inject(method = "wipe", at = @At("TAIL"))
	private static void spdcoop$wipe(CallbackInfo ci) { FadingLog.wipe(); }
}
