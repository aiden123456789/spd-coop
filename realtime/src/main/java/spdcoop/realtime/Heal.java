package spdcoop.realtime;

import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.food.PhantomMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.input.GameAction;
import java.util.ArrayList;
import java.util.List;
import spdcoop.realtime.logic.HealChoice;
import spdcoop.realtime.mixin.WaterskinAccess;

/**
 * One button that uses whatever heals the hero best. It only knows what the player knows: a potion that
 * has not been identified is left alone.
 */
public final class Heal {
	/** In the game's own list of keys, V to begin with. */
	public static final GameAction ACTION = new Key();
	public static final int DEFAULT_KEY = Input.Keys.V;
	/** Anything but water is used up whole, so it waits until this much of the hero's health is gone. */
	private static final float WORTH_IT = 0.25f;

	private Heal() {}

	private static final class Key extends GameAction {
		Key() { super("spdcoop_heal"); }
	}

	/** Puts the action in the game's list, after the game's own. */
	static void register() {
		GameAction first = SPDAction.NONE; // makes the game add its own before ours
		if (first == ACTION) throw new AssertionError();
	}

	/** The button went down: now, or as soon as the hero is free. */
	public static void press() {
		Hero h = Dungeon.hero;
		if (h == null || !h.isAlive()) return;
		if (h.ready || RealTime.replica != null) use(h); // the host waits by itself
		else if (RealTime.active()) QuickKeys.key(QuickKeys.HEAL, true);
	}

	/** Uses the best item at once, or says why not. Returns what was used, or null. */
	public static Item use(Hero h) {
		int missing = h.HT - h.HP;
		if (missing <= 0) {
			GLog.i("You are not hurt.");
			return null;
		}
		List<Item> items = new ArrayList<>();
		for (Item i : h.belongings.backpack) if (heals(h, i) > 0) items.add(i);
		if (items.isEmpty()) {
			GLog.w("You have nothing you know of that heals.");
			return null;
		}
		boolean healing = h.buff(Healing.class) != null, scratch = missing < h.HT * WORTH_IT;
		items.removeIf(i -> !(i instanceof Waterskin) && (scratch || healing && !(i instanceof PhantomMeat)));
		if (items.isEmpty()) {
			GLog.i(scratch ? "You are not hurt enough to use anything up." : "You are healing already.");
			return null;
		}
		Item best = items.get(HealChoice.pick(items.stream().mapToInt(i -> heals(h, i)).toArray(), missing));
		best.execute(h);
		return best;
	}

	/** How much health using this gives back, 0 if none or if the player cannot know. */
	private static int heals(Hero h, Item i) {
		if (h.belongings.lostInventory() && !i.keptThroughLostInventory()) return 0;
		if (i instanceof Waterskin w) return Math.round(((WaterskinAccess) w).spdcoop$volume() * h.HT * 0.05f);
		if (i instanceof PhantomMeat) return h.HT / 4;
		if (Dungeon.isChallenged(Challenges.NO_HEALING)) return 0; // these would poison
		if (i instanceof PotionOfHealing p) return p.isKnown() ? potion(h) : 0;
		if (i instanceof ElixirOfHoneyedHealing) return potion(h);
		if (i instanceof ElixirOfAquaticRejuvenation) return Dungeon.level.water[h.pos] ? h.HT * 3 / 2 : 0; // only works in water
		return 0;
	}

	private static int potion(Hero h) { return (int) (0.8f * h.HT + 14); }
}
