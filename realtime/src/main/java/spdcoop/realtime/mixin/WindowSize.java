package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Window.class)
public interface WindowSize {
	@Accessor("width") int spdcoop$width();
	@Accessor("height") int spdcoop$height();
}
