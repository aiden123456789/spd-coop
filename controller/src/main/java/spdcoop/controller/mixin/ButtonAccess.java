package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.watabou.noosa.PointerArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Button.class)
public interface ButtonAccess {
	@Accessor("hotArea") PointerArea spdcoop$area();
	@Invoker("onClick") void spdcoop$click();
	@Invoker("onPointerDown") void spdcoop$down();
	@Invoker("onPointerUp") void spdcoop$up();
}
