package spdcoop.realtime;

import java.lang.reflect.Field;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Smite;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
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
 * Abilities that nobody has to aim. For a duelist: those of her weapons that hit somebody, and a monk's flurry and kick. A Lunge or
 * Spike needs a gap to the enemy, which in real time is there for a moment only. So she holds it ready, does what she likes
 * meanwhile, and it goes to the first enemy who comes into its reach. A Combo Strike begins once she has begun to hit somebody.
 * A paladin's Smite is the same. A move of a gladiator's combo takes the place of his next ordinary attack. What is readied stays
 * so until it is used, or cannot be used any more.
 */
public final class Readied {
	/** @param key the weapon, or the ability of a monk or paladin, or the move of a combo, which comes with the next attack */
	private record Move(Object key, String name, IntSupplier reach, BooleanSupplier can, boolean strikes, CellSelector.Listener hit) {}
	private static final Map<Hero, Move> BY = new WeakHashMap<>();

	private Readied() {}

	public static boolean is(Hero h) { return BY.containsKey(h); }

	/** The ability of a weapon asks whom to hit. True if it is one of these, and is held ready. */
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
		BY.put(h, m);
		if (step(h)) return true;
		GLog.p(m.name + (m.key instanceof Combo.ComboMove ? " is readied for your next attack." : m.strikes ? " is readied, and begins once you hit somebody." : " is readied for the next enemy who comes into reach."));
		return true;
	}

	/** The hero attacks somebody. True if a move of a combo takes the place of that. */
	static boolean instead(Hero h, Char target) {
		Move move = BY.get(h);
		if (move == null || !(move.key instanceof Combo.ComboMove) || target.alignment != Char.Alignment.ENEMY || !move.can.getAsBoolean() || !Range.fits(move.reach.getAsInt(), target)) return false;
		BY.remove(h);
		move.hit.onSelect(target.pos);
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
		if (move.key instanceof Combo.ComboMove) {
			if (!move.can.getAsBoolean()) {
				BY.remove(h);
				GLog.w("Your combo is over, and " + move.name + " is not readied any more.");
			}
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
