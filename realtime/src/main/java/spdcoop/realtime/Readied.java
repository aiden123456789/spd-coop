package spdcoop.realtime;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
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
 * Abilities of a duelist that nobody has to aim: those of her weapons that hit somebody, and a monk's flurry and kick. A Lunge or
 * Spike needs a gap to the enemy, which in real time is there for a moment only. So she holds it ready, does what she likes
 * meanwhile, and it goes to the first enemy who comes into its reach. A Combo Strike begins once she has begun to hit somebody.
 */
public final class Readied {
	/** @param key the weapon, or the monk's ability */
	private record Move(Object key, String name, IntSupplier reach, BooleanSupplier can, boolean strikes, CellSelector.Listener hit) {}
	private static final Map<Hero, Move> BY = new WeakHashMap<>();

	private Readied() {}

	public static boolean is(Hero h) { return BY.containsKey(h); }

	/** The ability of a weapon asks whom to hit. True if it is one of these, and is held ready or called off. */
	public static boolean ready(Hero h, MeleeWeapon w, CellSelector.Listener hit) {
		if (!RealTime.active() || !Range.held(w)) return false;
		w.usesTargeting = false;
		return hold(h, new Move(w, Messages.titleCase(Messages.get(w, "ability_name")), () -> Range.of(h, w), () -> {
			MeleeWeapon.Charger c = Buff.affect(h, MeleeWeapon.Charger.class);
			return w.isEquipped(h) && c.charges + c.partialCharge >= w.abilityChargeUse(h, null);
		}, Range.strikes(w), hit));
	}

	/** The same for an ability of a monk. */
	public static boolean ready(Hero h, MonkEnergy.MonkAbility a, CellSelector.Listener hit) {
		if (!RealTime.active()) return false;
		return hold(h, new Move(a, Messages.titleCase(a.name()), Range::reach, () -> {
			MonkEnergy e = h.buff(MonkEnergy.class);
			return e != null && a.usable(e);
		}, false, hit));
	}

	private static boolean hold(Hero h, Move m) {
		Move now = BY.remove(h);
		if (now != null && now.key == m.key) {
			GLog.i(m.name + " is not readied any more.");
			return true;
		}
		BY.put(h, m);
		if (step(h)) return true;
		GLog.p(m.strikes ? m.name + " is readied, and begins once you hit somebody. Use it again to call it off."
				: m.name + " is readied for the next enemy who comes into reach. Use it again to call it off.");
		return true;
	}

	/** The enemy it can hit now, or null: the one she aimed at last, or else the nearest. Call it with that hero current. */
	private static Mob inReach(Hero h, int how) {
		Mob best = null;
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
		if (!h.isAlive() || move.key instanceof MeleeWeapon w && !w.isEquipped(h)) {
			BY.remove(h);
			return false;
		}
		if (h.paralysed > 0 || h.rooted || !move.can.getAsBoolean() || move.strikes && !hits(h)) return false;
		Mob foe = inReach(h, move.reach.getAsInt());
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
