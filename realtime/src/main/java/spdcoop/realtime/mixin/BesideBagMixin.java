package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.ui.Tag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTabbed;
import com.watabou.noosa.Game;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.api.AbilitySlot;
import spdcoop.api.SlotPick;
import spdcoop.realtime.ui.PickTag;

/** When something for a slot is picked from the bag, the ability button of the hero's subclass stands at the right side of the window. */
@Mixin(WndBag.class)
abstract class BesideBagMixin extends WndTabbed {
	@Inject(method = "<init>(Lcom/shatteredpixel/shatteredpixeldungeon/items/bags/Bag;Lcom/shatteredpixel/shatteredpixeldungeon/windows/WndBag$ItemSelector;)V", at = @At("TAIL"))
	private void spdcoop$beside(Bag bag, WndBag.ItemSelector selector, CallbackInfo ci) {
		if (!(selector instanceof SlotPick pick) || AbilitySlot.own(Dungeon.hero) == null) return;
		PickTag tag = new PickTag(() -> {
			hide();
			pick.beside();
		});
		tag.flip(true); // its straight side is on the window
		// The window only draws within its camera, so that has to become wider, or higher where there is no room at the side.
		float more = Tag.SIZE * camera.zoom, wide = camera.screenWidth();
		if (wide + more <= Game.width) {
			tag.setPos(chrome.x + chrome.width, 4);
			camera.resize(camera.width + Tag.SIZE, camera.height);
			camera.x = (int) Math.min(camera.x, Game.width - wide - more);
		} else {
			tag.setPos(width - Tag.SIZE, chrome.y - Tag.SIZE);
			camera.resize(camera.width, camera.height + Tag.SIZE);
			camera.scroll.y -= Tag.SIZE;
			camera.y = (int) Math.max(0, camera.y - more);
		}
		add(tag);
	}
}
