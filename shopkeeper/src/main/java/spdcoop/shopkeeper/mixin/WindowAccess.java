package spdcoop.shopkeeper.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A window's size, needed to add a row below what it already holds. */
@Mixin(Window.class)
public interface WindowAccess {
	@Accessor("width") int spdcoop$width();
	@Accessor("height") int spdcoop$height();
}
