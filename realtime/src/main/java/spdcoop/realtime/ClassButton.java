package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import spdcoop.api.AbilityChoice;
import spdcoop.api.ClassItem;
import spdcoop.api.Feel;

/** The ability button where it uses an item: what the player has put on it, a duelist's weapon, or the item of the class. */
public final class ClassButton {
	private ClassButton() {}

	/** Uses it now, or as soon as the hero is free. False if nothing is on the button. */
	public static boolean press() {
		Hero h = Dungeon.hero;
		if (h == null || !h.isAlive()) return false;
		Item item = ClassItem.onButton(h);
		if (item == null) {
			if (!AbilityChoice.made(h)) return false;
			GLog.w("None of that left. Hold the button to choose something else.");
			Feel.refused.run();
			return true;
		}
		if (ClassItem.aimed(item)) Ranged.take(item);
		else if (h.ready || RealTime.replica != null) item.execute(h); // the host waits by itself
		else if (RealTime.active()) {
			QuickKeys.key(QuickKeys.CLASS_ITEM, true);
			QuickKeys.key(QuickKeys.CLASS_ITEM, false);
		}
		return true;
	}
}
