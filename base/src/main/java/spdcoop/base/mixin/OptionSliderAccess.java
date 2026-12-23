package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(OptionSlider.class)
public interface OptionSliderAccess {
	@Accessor("title") RenderedTextBlock spdcoop$title();
	@Accessor("title") void spdcoop$title(RenderedTextBlock title);
}
