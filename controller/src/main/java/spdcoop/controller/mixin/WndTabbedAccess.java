package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.windows.WndTabbed;
import java.util.ArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The tabs' own class is not visible from here. They are all buttons. */
@Mixin(WndTabbed.class)
public interface WndTabbedAccess {
	@SuppressWarnings("rawtypes")
	@Accessor("tabs") ArrayList spdcoop$tabs();
}
