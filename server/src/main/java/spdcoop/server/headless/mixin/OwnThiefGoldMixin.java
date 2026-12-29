package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.server.Loot;

/** A fleeing thief loses gold for every hero of the run. */
@Mixin(Thief.class)
abstract class OwnThiefGoldMixin {
	@Redirect(method = "defenseProc", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/levels/Level;drop(Lcom/shatteredpixel/shatteredpixeldungeon/items/Item;I)Lcom/shatteredpixel/shatteredpixeldungeon/items/Heap;"))
	private Heap spdcoop$own(Level level, Item item, int cell) { return Loot.give(level, item, cell); }
}
