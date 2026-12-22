package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.InventoryPane;
import java.util.ArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(InventoryPane.class)
public interface InventoryPaneAccess {
	@Accessor("instance") static InventoryPane spdcoop$instance() { throw new AssertionError(); }
	/** The buttons of the bags, a private class of the pane's. */
	@SuppressWarnings("rawtypes")
	@Accessor("bags") ArrayList spdcoop$bags();
}
