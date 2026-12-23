package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Button.class)
public interface ButtonAccess {
	@Invoker("onClick") void spdcoop$click();
	@Invoker("onPointerDown") void spdcoop$down();
	@Invoker("onPointerUp") void spdcoop$up();
}
