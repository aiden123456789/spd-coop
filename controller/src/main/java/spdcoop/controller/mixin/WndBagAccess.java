package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(WndBag.class)
public interface WndBagAccess {
	/** Who waits for an item out of this bag, or null. */
	@Accessor("selector") WndBag.ItemSelector spdcoop$selector();
}
