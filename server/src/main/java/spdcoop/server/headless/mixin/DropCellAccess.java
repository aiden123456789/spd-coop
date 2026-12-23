package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The game's own choice of a cell to lay an item on, for the party's share of a floor. */
@Mixin(RegularLevel.class)
public interface DropCellAccess {
	/** A free cell in an ordinary room, off the traps that destroy items, or -1. */
	@Invoker("randomDropCell")
	int spdcoop$dropCell();
}
