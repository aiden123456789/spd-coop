package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(OptionSlider.class)
public interface SliderAccess {
	@Accessor("minVal") int spdcoop$least();
	@Accessor("maxVal") int spdcoop$most();
	@Invoker("onChange") void spdcoop$changed();
}
