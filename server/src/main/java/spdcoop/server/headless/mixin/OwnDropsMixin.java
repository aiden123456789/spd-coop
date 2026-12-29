package spdcoop.server.headless.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Loot;

/** Whose it is that comes to lie on a floor, by the rules of {@link Loot}. */
@Mixin(Level.class)
abstract class OwnDropsMixin {
	@WrapMethod(method = "drop")
	private Heap spdcoop$own(Item item, int cell, Operation<Heap> original) {
		Level level = (Level) (Object) this;
		Heap heap = Loot.dropped(level, item, cell);
		return heap != null ? heap : original.call(item, Loot.landing(level, cell));
	}

	@Inject(method = "addItemToSpawn", at = @At("HEAD"))
	private void spdcoop$needed(Item item, CallbackInfo ci) { Loot.needed(item); }
}
