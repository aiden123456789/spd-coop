package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.ItemSlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.watabou.noosa.Image;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(QuickSlotButton.class)
public interface QuickSlotButtonAccess {
	@Accessor("instance") static QuickSlotButton[] spdcoop$quickslots() { throw new AssertionError(); }
	@Accessor("slot") ItemSlot spdcoop$itemSlot();
	@Accessor("crossM") Image spdcoop$cross();
}
