package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.headless.Stage;

/** Shows the players' windows a hero reading a scroll. The sprite here is only a stand-in and says nothing. */
@Mixin(Scroll.class)
abstract class ScrollReadMixin extends Item {
	@Inject(method = "readAnimation", at = @At("TAIL"))
	private void spdcoop$show(CallbackInfo ci) { Stage.pose(curUser.sprite, "read", new int[0]); }
}
