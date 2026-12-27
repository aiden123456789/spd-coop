package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import org.spongepowered.asm.mixin.Mixin;
import spdcoop.realtime.TurnsLeft;

/** Being out of time has no icon in the original, where it is over at once. Here it takes a while, so it says what it is and how long it lasts. */
@Mixin({TimeStasis.class, TimekeepersHourglass.timeStasis.class})
abstract class StasisMixin extends Buff {
	@Override public int icon() { return TurnsLeft.counts() ? BuffIndicator.TIME : BuffIndicator.NONE; }
	@Override public String iconTextDisplay() { return Integer.toString((int) visualcooldown()); }
	@Override public String name() { return "Frozen in time"; }
	@Override public String desc() {
		return "Time has stopped for you. You cannot act, but nothing can hurt you or see you either. Enemies may lose track of you.\n\nTurns left: " + dispTurns(visualcooldown()) + ".";
	}
}
