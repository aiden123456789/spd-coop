package spdcoop.realtime;

import java.lang.reflect.Field;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Smite;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greataxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Katana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rapier;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;
import java.util.Map;
import java.util.WeakHashMap;
import spdcoop.api.Range;

/**
 * Abilities that nobody has to aim: those of a duelist's weapons that hit somebody, a monk's flurry and kick, a paladin's Smite and the
 * moves of a gladiator's combo. Each takes the place of the hero's next ordinary attack. Only a Lunge and a Spike need a gap to the
 * enemy, which in real time is there for a moment, so they go to the first enemy who comes into their reach. What is readied stays so
 * until it is used, or cannot be used any more.
 */
public final class Readied {
	/**
	 * @param key the weapon, or the ability of a monk or paladin, or the move of a combo
	 * @param first it goes to the first enemy in reach, and not with the next attack
	 */
	private record Move(Object key, String name, IntSupplier reach, BooleanSupplier can, boolean first, CellSelector.Listener hit) {}
	private static final Map<Hero, Move> BY = new WeakHashMap<>();
	/**
	 * What a weapon's ability has cost already. It is paid when it is readied, so that the weapon recharges while it waits.
	 *
	 * @param at when the blow began, or NaN while it is held ready
	 */
	private record Paid(MeleeWeapon weapon, float charge, float at) {}
	private static final Map<Hero, Paid> PAID = new WeakHashMap<>();
	/** Seconds in which a blow has to land. After that it could not be made, and the charge is given back. */
	private static final float LANDS = 3;

	private Readied() {}

	public static boolean is(Hero h) { return BY.containsKey(h); }

	/** The ability of a weapon asks whom to hit. True if it is one of these, and is held ready. */
	public static boolean ready(Hero h, MeleeWeapon w, CellSelector.Listener hit) {
		if (!RealTime.active() || !Range.held(w)) return false;
		w.usesTargeting = false;
		if (!fit(h, w)) {
			GLog.w(Messages.get(w, "ability_cant_use"));
			return true;
		}
		return hold(h, new Move(w, Messages.titleCase(Messages.get(w, "ability_name")), () -> Range.of(h, w), () -> w.isEquipped(h) && fit(h, w), Range.gap(w), hit));
	}

	/** Whether the ability of this weapon is held ready. */
	public static boolean holds(Hero h, MeleeWeapon w) {
		Move m = BY.get(h);
		return m != null && m.key == w && m.can.getAsBoolean();
	}

	private static void pay(Hero h, MeleeWeapon w) {
		float use = w.abilityChargeUse(h, null);
		MeleeWeapon.Charger c = Buff.affect(h, MeleeWeapon.Charger.class);
		c.partialCharge -= use; // as MeleeWeapon.beforeAbilityUsed does
		while (c.partialCharge < 0 && c.charges > 0) {
			c.charges--;
			c.partialCharge++;
		}
		PAID.put(h, new Paid(w, use, Float.NaN));
		Item.updateQuickslot();
	}

	/** The blow is made now. */
	private static void begins(Hero h) { PAID.computeIfPresent(h, (k, p) -> new Paid(p.weapon, p.charge, RealTime.real())); }

	/** What an ability costs as it is used: nothing if it was held ready. */
	public static float cost(Hero h, MeleeWeapon w, float use) {
		Paid p = PAID.get(h);
		if (p == null || p.weapon != w || Float.isNaN(p.at)) return use;
		PAID.remove(h);
		return 0;
	}

	private static void refund(Hero h) {
		Paid p = PAID.remove(h);
		if (p != null) Buff.affect(h, MeleeWeapon.Charger.class).gainCharge(p.charge);
	}

	/** What to give back to a hero who is saved now. Nothing is held ready after loading. */
	public static float owed(Hero h) {
		Paid p = PAID.get(h);
		return p == null ? 0 : p.charge;
	}

	/** A greataxe's Retribution needs a hero below half of their health. */
	private static boolean fit(Hero h, MeleeWeapon w) { return !(w instanceof Greataxe) || h.HP / (float) h.HT < 0.5f; }

	/** The same for an ability of a monk. */
	public static boolean ready(Hero h, MonkEnergy.MonkAbility a, CellSelector.Listener hit) {
		if (!RealTime.active()) return false;
		// With bare hands, whatever the weapon she holds reaches.
		return hold(h, new Move(a, Messages.titleCase(a.name()), () -> Range.tiles(1), () -> {
			MonkEnergy e = h.buff(MonkEnergy.class);
			return e != null && a.usable(e);
		}, false, hit));
	}

	/** The same for a paladin's Smite. */
	public static boolean ready(Hero h, Smite spell, HolyTome tome, CellSelector.Listener hit) {
		if (!RealTime.active() || tome == null) return false;
		return hold(h, new Move(spell, Messages.titleCase(spell.name()), Range::reach, () -> tome.canCast(h, spell), false, hit));
	}

	/** The same for a move of a combo that needs him right beside the enemy. False if his moves leap, and have to be aimed. */
	public static boolean ready(Hero h, Combo c, Combo.ComboMove move, CellSelector.Listener hit) {
		if (!RealTime.active() || Range.leaps(h)) return false;
		return hold(h, new Move(move, Messages.titleCase(move.title()), Range::reach, () -> h.buff(Combo.class) == c && c.canUseMove(move), false, new CellSelector.Listener() {
			@Override
			public void onSelect(Integer cell) {
				uses(move); // the game remembers only one, and somebody else may have picked another since
				hit.onSelect(cell);
			}
			@Override public String prompt() { return hit.prompt(); }
		}));
	}

	private static void uses(Combo.ComboMove move) {
		try {
			Field f = Combo.class.getDeclaredField("moveBeingUsed");
			f.setAccessible(true);
			f.set(null, move);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static boolean hold(Hero h, Move m) {
		Move now = BY.get(h);
		if (now != null && now.can.getAsBoolean()) {
			GLog.i(now.name + " is readied already.");
			return true;
		}
		refund(h); // what was held ready before cannot be used any more
		BY.put(h, m);
		if (m.key instanceof MeleeWeapon w) pay(h, w);
		if (step(h)) return true;
		GLog.p(m.name + (m.first ? " is readied for the first enemy who comes into reach." : " is readied for your next attack."));
		return true;
	}

	/** Whether what is readied would take the place of an attack on this one. */
	public static boolean replaces(Hero h, Char target) {
		Move move = BY.get(h);
		return move != null && !move.first && !(move.key instanceof MeleeWeapon w && !w.isEquipped(h)) && target.alignment == Char.Alignment.ENEMY && move.can.getAsBoolean() && Range.fits(move.reach.getAsInt(), target);
	}

	/** The hero attacks somebody. True if what is readied takes the place of that. */
	static boolean instead(Hero h, Char target) {
		if (!replaces(h, target)) return false;
		Move move = BY.remove(h);
		begins(h);
		move.hit.onSelect(target.pos);
		return true;
	}

	/** Whether there is a free tile to lunge to, from which this one can be hit. */
	private static boolean lands(Hero h, MeleeWeapon w, Mob m) {
		for (int by : PathFinder.NEIGHBOURS8) {
			int c = h.pos + by;
			if (Dungeon.level.distance(c, m.pos) <= w.reachFactor(h) && Actor.findChar(c) == null && (Dungeon.level.passable[c] || Dungeon.level.avoid[c] && h.flying)) return true;
		}
		return false;
	}

	/** The enemy it can hit now, or null: the one she aimed at last, or else the nearest. Call it with that hero current. */
	private static Mob inReach(Hero h, MeleeWeapon w, int how) {
		Mob best = null;
		for (Mob m : Dungeon.level.mobs) {
			if (m.alignment != Char.Alignment.ENEMY || !m.isAlive() || m.invisible > 0 || !Dungeon.level.heroFOV[m.pos] || h.isCharmedBy(m) || !Range.fits(how, m) || lunges(w) && !lands(h, w, m)) continue;
			if (m.id() == ((RtHero) h).spdcoop$tapped()) return m;
			if (best == null || Dungeon.level.distance(h.pos, m.pos) < Dungeon.level.distance(h.pos, best.pos)) best = m;
		}
		return best;
	}

	private static boolean lunges(MeleeWeapon w) { return w instanceof Rapier || w instanceof Katana; }

	/** Called on every beat, with that hero current. True if the move is made now. */
	static boolean step(Hero h) {
		Paid paid = PAID.get(h);
		if (paid != null && Math.abs(RealTime.real() - paid.at) > LANDS) refund(h);
		Move move = BY.get(h);
		if (move == null) return false;
		if (!h.isAlive() || move.key instanceof MeleeWeapon held && !held.isEquipped(h)) {
			BY.remove(h);
			refund(h);
			return false;
		}
		if (move.key instanceof Combo.ComboMove) {
			if (!move.can.getAsBoolean()) {
				BY.remove(h);
				GLog.w("Your combo is over, and " + move.name + " is not readied any more.");
			}
			return false;
		}
		if (!move.first || !(move.key instanceof MeleeWeapon w)) return false;
		if (h.paralysed > 0 || h.rooted && lunges(w) || !move.can.getAsBoolean()) return false;
		Mob foe = inReach(h, w, move.reach.getAsInt());
		if (foe == null) return false;
		if (!h.ready) { // after this step, if they are still there then
			NextInput.drop(h);
			if (h.curAction != null) h.interrupt();
			return false;
		}
		BY.remove(h);
		begins(h);
		move.hit.onSelect(foe.pos);
		return true;
	}
}
