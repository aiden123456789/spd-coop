package spdcoop.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.client.NetGame;

/** Says whose thrown weapon it is. */
@Mixin(Heap.class)
abstract class HeapNameMixin {
	@ModifyReturnValue(method = "title", at = @At("RETURN"))
	private String spdcoop$whose(String title) {
		String keeper = NetGame.keeper((Heap) (Object) this);
		return keeper == null ? title : Messages.capitalize(keeper) + "'s " + title;
	}
}
