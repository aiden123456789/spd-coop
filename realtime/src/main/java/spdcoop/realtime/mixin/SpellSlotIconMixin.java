package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.api.KitSlot;

/** A spell in a quickslot looks as it does in the spellbook. The next item that is shown there brings back the picture of all items. */
@Mixin(ItemSprite.class)
abstract class SpellSlotIconMixin {
	@Inject(method = "view(Lcom/shatteredpixel/shatteredpixeldungeon/items/Item;)Lcom/shatteredpixel/shatteredpixeldungeon/sprites/ItemSprite;", at = @At("TAIL"))
	private void spdcoop$spell(Item item, CallbackInfoReturnable<ItemSprite> cir) {
		if (!(item instanceof KitSlot s)) return;
		ItemSprite self = (ItemSprite) (Object) this;
		HeroIcon icon = s.icon();
		if (icon == null) return;
		self.texture = icon.texture;
		self.frame(icon.frame());
		self.rm = icon.rm;
		self.gm = icon.gm;
		self.bm = icon.bm;
	}
}
