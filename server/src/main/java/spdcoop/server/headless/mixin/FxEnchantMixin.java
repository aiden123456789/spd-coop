package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.Enchanting;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Fx;
import spdcoop.server.headless.Stage;

/** The players' windows show it. See {@link spdcoop.server.Fx}. */
@Mixin(Enchanting.class)
abstract class FxEnchantMixin {
	@Inject(method = "show", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$tell(Char c, Item item, CallbackInfo ci) {
		ItemSprite.Glowing glow = item.glowing();
		Stage.fx(Fx.ENCHANT, c.id(), item.image(), glow == null ? 0 : 1, glow == null ? 0 : glow.color);
		ci.cancel();
	}
}
