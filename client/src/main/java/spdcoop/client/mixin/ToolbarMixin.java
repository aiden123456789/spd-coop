package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.watabou.noosa.Image;
import java.lang.reflect.Field;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;

/**
 * The clock on the Wait button is faded while waiting does nothing. The button itself stays on, since the
 * game asks it whether the key that also picks things up may be used.
 */
@Mixin(Toolbar.class)
abstract class ToolbarMixin {
	@Unique private Image spdcoop$clock;
	@Unique private boolean spdcoop$faded;

	@Inject(method = "createChildren", at = @At("TAIL"))
	private void spdcoop$findClock(CallbackInfo ci) {
		try {
			Field wait = Toolbar.class.getDeclaredField("btnWait"); // of a hidden type, which no shadow can name
			wait.setAccessible(true);
			Field icon = wait.getType().getDeclaredField("icon");
			icon.setAccessible(true);
			spdcoop$clock = (Image) icon.get(wait.get(this));
		} catch (ReflectiveOperationException e) {
			spdcoop$clock = null; // it is never faded then, and works all the same
		}
	}

	@Inject(method = "update", at = @At("TAIL"))
	private void spdcoop$fade(CallbackInfo ci) {
		if (spdcoop$clock == null) return;
		boolean off = NetGame.active() && !NetGame.canWait();
		if (off) spdcoop$clock.alpha(0.4f);
		else if (spdcoop$faded) spdcoop$clock.alpha(1);
		spdcoop$faded = off;
	}
}
