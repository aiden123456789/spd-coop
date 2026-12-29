package spdcoop.controller.mixin;

import com.watabou.input.PointerEvent;
import com.watabou.noosa.PointerArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PointerArea.class)
public interface HoverAccess {
	@Invoker("onHoverStart") void spdcoop$hover(PointerEvent event);
}
