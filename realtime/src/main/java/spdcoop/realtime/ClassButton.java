package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import spdcoop.api.AbilityChoice;
import spdcoop.api.ClassItem;
import spdcoop.api.Feel;
import spdcoop.api.StepAim;

/** A button that uses an item: the ability button, with what the player has put on it, a duelist's weapon or the item of the class, or any other one the player has put something on. */
public final class ClassButton {
	/** The button that waits until the hero is free. */
	private static String last = AbilityChoice.ABILITY;

	private ClassButton() {}

	/** The hero is free now. */
	public static void again() { press(last); }

	/** The ability button. */
	public static boolean press() { return press(AbilityChoice.ABILITY); }

	/** Uses it now, or as soon as the hero is free. False if nothing is on the button. */
	public static boolean press(String button) {
		Hero h = Dungeon.hero;
		if (h == null || !h.isAlive()) return false;
		Item item = ClassItem.onButton(h, button);
		if (item == null) {
			if (!AbilityChoice.made(h, button)) return false;
			GLog.w("None of that left. Hold the button to choose something else.");
			Feel.refused.run();
			return true;
		}
		if (StepAim.active() && StepAim.from(item)) StepAim.confirm();
		else if (ClassItem.aimed(item)) Ranged.take(item);
		else if (h.ready || RealTime.replica != null) item.execute(h); // the host waits by itself
		else if (RealTime.active()) {
			last = button;
			QuickKeys.key(QuickKeys.CLASS_ITEM, true);
			QuickKeys.key(QuickKeys.CLASS_ITEM, false);
		}
		return true;
	}
}
