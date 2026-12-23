package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemSlot;
import com.watabou.noosa.Image;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.api.Junk;

/** A small coin in the lower left corner of an item that is marked to be sold. */
@Mixin(ItemSlot.class)
abstract class ItemSlotMixin extends Button {
	@Shadow protected Item item;
	@Unique private Image spdcoop$coin;

	@Inject(method = "updateText", at = @At("HEAD"))
	private void spdcoop$mark(CallbackInfo ci) {
		boolean junk = Junk.is(item);
		if (junk && spdcoop$coin == null) {
			add(spdcoop$coin = Icons.COIN_SML.get());
		}
		if (spdcoop$coin != null) spdcoop$coin.visible = junk;
	}

	@Inject(method = "layout", at = @At("TAIL"))
	private void spdcoop$place(CallbackInfo ci) {
		if (spdcoop$coin == null) return;
		spdcoop$coin.x = x + 1;
		spdcoop$coin.y = y + height - spdcoop$coin.height() - 1;
		PixelScene.align(spdcoop$coin);
	}
}
