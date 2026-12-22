package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(StatusPane.class)
public interface StatusPaneAccess {
	/** The level the pane has written down, or -1 to have it written, and placed, again. */
	@Accessor("lastLvl") void spdcoop$lastLevel(int level);
}
