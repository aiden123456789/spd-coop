package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.noosa.Image;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.client.NetGame;

/** What another player threw is theirs to pick up, and looks faint to everyone else. */
@Mixin(ItemSprite.class)
abstract class HeapSpriteMixin extends Image {
	@Inject(method = "view(Lcom/shatteredpixel/shatteredpixeldungeon/items/Heap;)Lcom/shatteredpixel/shatteredpixeldungeon/sprites/ItemSprite;", at = @At("TAIL"))
	private void spdcoop$faint(Heap heap, CallbackInfoReturnable<ItemSprite> cir) { if (NetGame.keeper(heap) != null) alpha(0.45f); }
}
