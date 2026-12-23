package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.RadialMenu;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RadialMenu.class)
public interface HealWheelAccess {
	/** What the wheel points at, or -1. */
	@Accessor("selectedIdx") int spdcoop$selected();
	@Accessor("titleTxt") RenderedTextBlock spdcoop$title();
}
