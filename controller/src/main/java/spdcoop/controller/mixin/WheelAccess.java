package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.RadialMenu;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RadialMenu.class)
public interface WheelAccess {
	/** What the wheel points at, or -1. */
	@Accessor("selectedIdx") int spdcoop$selected();
	@Accessor("titleTxt") RenderedTextBlock spdcoop$title();
	@Accessor("descTxt") RenderedTextBlock spdcoop$words();
}
