package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.InventoryPane;
import com.watabou.noosa.Image;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The crosshair the inventory puts on whoever its item is aimed at. */
@Mixin(InventoryPane.class)
public interface CrossAccess {
	@Accessor("crossM") static Image spdcoop$cross() { throw new AssertionError(); }
}
