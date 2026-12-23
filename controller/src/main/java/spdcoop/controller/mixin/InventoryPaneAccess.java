package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.InventoryPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventorySlot;
import java.util.ArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(InventoryPane.class)
public interface InventoryPaneAccess {
	@Accessor("instance") static InventoryPane spdcoop$instance() { throw new AssertionError(); }
	/** The slots of what the hero wears. */
	@Accessor("equipped") ArrayList<InventorySlot> spdcoop$worn();
	/** The slots of the bag that is open. */
	@Accessor("bagItems") ArrayList<InventorySlot> spdcoop$items();
	/** The buttons of the bags, a private class of the pane's. */
	@SuppressWarnings("rawtypes")
	@Accessor("bags") ArrayList spdcoop$bags();
}
