package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sai;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import java.util.Map;
import java.util.WeakHashMap;
import spdcoop.api.Range;

/**
 * Abilities of a duelist that nobody has to aim. A Lunge or Spike needs a gap to the enemy, which in real time is there for a
 * moment only. So she holds it ready, does what she likes meanwhile, and it goes to the first enemy who comes into its reach, as
 * do a Harvest and a Heavy Blow. A Combo Strike begins once she has begun to hit somebody.
 */
public final class Readied {
	private record Move(MeleeWeapon weapon, CellSelector.Listener hit) {}
	private static final Map<Hero, Move> BY = new WeakHashMap<>();

	private Readied() {}

	public static boolean is(Hero h) { return BY.containsKey(h); }

	/** The ability asks whom to hit. True if it is one of these, and is held ready or called off. */
	public static boolean ready(Hero h, MeleeWeapon w, CellSelector.Listener hit) {
		if (!RealTime.active() || !Range.held(w)) return false;
		Move now = BY.remove(h);
		if (now != null && now.weapon == w) {
			GLog.i(name(w) + " is not readied any more.");
			w.usesTargeting = false;
			return true;
		}
		BY.put(h, new Move(w, hit));
		w.usesTargeting = false;
		if (step(h)) return true;
		GLog.p(Range.strikes(w) ? name(w) + " is readied, and begins once you hit somebody. Use it again to call it off." : name(w) + " is readied for the next enemy who comes into reach. Use it again to call it off.");
		return true;
	}

	private static String name(MeleeWeapon w) { return Messages.titleCase(Messages.get(w, "ability_name")); }

	/** The enemy it can hit now, or null: the one she aimed at last, or else the nearest. Call it with that hero current. */
	private static Mob inReach(Hero h, MeleeWeapon w) {
		Mob best = null;
		int how = Range.of(h, w);
		for (Mob m : Dungeon.level.mobs) {
			if (m.alignment != Char.Alignment.ENEMY || !m.isAlive() || m.invisible > 0 || !Dungeon.level.heroFOV[m.pos] || h.isCharmedBy(m) || !Range.fits(how, m)) continue;
			if (m.id() == ((RtHero) h).spdcoop$tapped()) return m;
			if (best == null || Dungeon.level.distance(h.pos, m.pos) < Dungeon.level.distance(h.pos, best.pos)) best = m;
		}
		return best;
	}

	/** Whether she has hit somebody just now. */
	private static boolean hits(Hero h) {
		Sai.ComboStrikeTracker t = h.buff(Sai.ComboStrikeTracker.class);
		return t != null;
	}

	/** Called on every beat, with that hero current. True if the move is made now. */
	static boolean step(Hero h) {
		Move move = BY.get(h);
		if (move == null) return false;
		MeleeWeapon w = move.weapon;
		if (!h.isAlive() || !w.isEquipped(h)) {
			BY.remove(h);
			return false;
		}
		MeleeWeapon.Charger c = Buff.affect(h, MeleeWeapon.Charger.class);
		if (h.paralysed > 0 || h.rooted || c.charges + c.partialCharge < w.abilityChargeUse(h, null) || Range.strikes(w) && !hits(h)) return false;
		Mob foe = inReach(h, w);
		if (foe == null) return false;
		if (!h.ready) { // after this step, if they are still there then
			NextInput.drop(h);
			if (h.curAction != null) h.interrupt();
			return false;
		}
		BY.remove(h);
		move.hit.onSelect(foe.pos);
		return true;
	}
}
