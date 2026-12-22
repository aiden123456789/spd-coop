package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Button.class)
public interface ButtonPress {
	@Invoker("onClick") void spdcoop$press();
}
