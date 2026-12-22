package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventoryPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.watabou.noosa.Game;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.RealTime;

/**
 * The original greys the toolbar and the inventory out while the hero is busy. In real time that is
 * on and off with every step, so here only a longer wait does it. Each button still checks for itself
 * whether the hero is free.
 */
@Mixin({Toolbar.class, InventoryPane.class})
abstract class SteadyBarMixin {
	/** Seconds the hero has to be busy for. Longer than a turn in a fight. */
	@Unique private static final float BUSY = 1;
	@Unique private float spdcoop$readyAt = Float.NEGATIVE_INFINITY;

	@Redirect(method = "update", at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;ready:Z", opcode = Opcodes.GETFIELD))
	private boolean spdcoop$steady(Hero h) {
		if (h.ready) spdcoop$readyAt = Game.timeTotal;
		if (RealTime.replica == null && !RealTime.active()) return h.ready;
		return Game.timeTotal - spdcoop$readyAt < BUSY;
	}
}
