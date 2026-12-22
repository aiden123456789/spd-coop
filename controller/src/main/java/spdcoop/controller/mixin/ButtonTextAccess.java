package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(StyledButton.class)
public interface ButtonTextAccess {
	@Accessor("text") RenderedTextBlock spdcoop$text();
}
