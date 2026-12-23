package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.api.Junk;

/** What one player calls junk is not marked for whoever finds it. */
@Mixin(Level.class)
abstract class LevelDropMixin {
	@Inject(method = "drop", at = @At("HEAD"))
	private void spdcoop$unmark(Item item, int cell, CallbackInfoReturnable<Heap> cir) { if (item != null) ((Junk) item).spdcoop$junk(false); }
}
