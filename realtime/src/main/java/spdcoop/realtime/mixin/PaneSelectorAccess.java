package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.InventoryPane;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(InventoryPane.class)
public interface PaneSelectorAccess {
	@Accessor("selector") void spdcoop$selector(WndBag.ItemSelector s);
}
