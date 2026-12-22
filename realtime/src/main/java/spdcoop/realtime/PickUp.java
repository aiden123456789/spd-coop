package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.Guidebook;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CeremonialCandle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import java.util.ArrayList;

/** A hero picks up whatever they walk over, without stopping. What doesn't fit in the bag stays where it is. */
public final class PickUp {
	private PickUp() {}

	/** Everything loose on the hero's cell. Chests, shop goods and the like still need a click. */
	public static void sweep(Hero hero) {
		Heap heap = Dungeon.level.heaps.get(hero.pos);
		if (heap == null || heap.type != Heap.Type.HEAP) return;
		for (Item item : new ArrayList<>(heap.items)) {
			if (leave(hero, item) || !item.doPickUp(hero)) continue;
			heap.remove(item);
			if (!quiet(hero, item)) GLog.i(Messages.capitalize(Messages.get(hero, "you_now_have", item.name())));
		}
	}

	/** Things a player walking past would not want to touch. A click still takes them. */
	private static boolean leave(Hero hero, Item item) {
		if (item instanceof Bomb b) return b.fuse != null; // picking it up would put it out
		if (item instanceof CeremonialCandle) { // set down for the ritual
			return CeremonialCandle.ritualPos != 0 && Dungeon.level.distance(hero.pos, CeremonialCandle.ritualPos) <= 1;
		}
		if (item instanceof Dewdrop) { // of no use right now, and the game would say so every time
			Waterskin flask = hero.belongings.getItem(Waterskin.class);
			return (flask == null || flask.isFull()) && hero.HP >= hero.HT && !hero.hasTalent(Talent.SHIELDING_DEW);
		}
		return false;
	}

	/** Items that say so themselves, the same ones as in the original. */
	private static boolean quiet(Hero hero, Item item) {
		return item instanceof Dewdrop || item instanceof Key || item instanceof Guidebook
				|| item instanceof TimekeepersHourglass.sandBag || item instanceof DriedRose.Petal
				|| item instanceof MissileWeapon m && !MissileWeapon.UpgradedSetTracker.pickupValid(hero, m);
	}
}
