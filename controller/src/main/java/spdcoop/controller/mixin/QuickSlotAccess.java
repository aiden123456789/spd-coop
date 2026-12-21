package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(QuickSlotButton.class)
public interface QuickSlotAccess {
	@Accessor("instance") static QuickSlotButton[] spdcoop$slots() { throw new AssertionError(); }
}
