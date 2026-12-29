package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.watabou.utils.SparseArray;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.server.Loot;

/** A blast hits everyone's things. */
@Mixin(Bomb.class)
abstract class BlastMixin {
	@Redirect(method = "explode", at = @At(value = "INVOKE", target = "Lcom/watabou/utils/SparseArray;get(I)Ljava/lang/Object;"))
	private Object spdcoop$others(SparseArray<?> heaps, int cell) {
		Loot.others(cell, Heap::explode);
		return heaps.get(cell);
	}
}
