package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderedTextBlock.class)
public interface TextColourAccess {
	@Accessor("color") int spdcoop$colour();
}
