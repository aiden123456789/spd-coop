package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalGuardian;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import java.util.List;
import spdcoop.api.Balance;

/**
 * How long a step takes. Normally everyone walks at the quick real-time pace. In a fight a step takes
 * a turn, like an attack, so it goes turn by turn and leaves time to think. The clock itself runs a
 * little quicker then: see {@link RealTime#turnSeconds}. This is so on every difficulty.
 */
public final class Pace {
	private Pace() {}

	/** Turns one of the hero's steps takes at normal speed. */
	public static float heroStep(Hero h) {
		return fighting(h) ? Balance.get().heroAttack() : Balance.get().heroStep();
	}

	/**
	 * Turns one of this creature's steps takes at normal speed. Whatever a fighting hero can see, and
	 * whatever is after them, keeps to turns.
	 */
	public static float mobStep(Mob m) {
		return byTurns(m) ? Balance.get().heroAttack() : Balance.get().enemyStep();
	}

	/** Whether this creature takes part in a hero's fight. */
	public static boolean byTurns(Mob m) {
		if (m instanceof Sentinel) return false; // it counts by itself
		for (Hero h : RealTime.heroes()) if (h.isAlive() && (sees(h, m) || after(m, h)) && fighting(h)) return true;
		return false;
	}

	/** Seconds a turn lasts while nobody on the floor can do anything with it. */
	static final float WAITING = 0.25f;

	/** What holds a hero who can do nothing, and ends by itself. */
	private static final List<Class<? extends Buff>> HOLDS = List.of(Paralysis.class, Frost.class, TimeStasis.class, TimekeepersHourglass.timeStasis.class);

	/** Whether this hero is paralysed, frozen or asleep with no enemy near, and so only waits for it to end. */
	static boolean waits(Hero h) { return h.paralysed > 0 && (outOfTime(h) || !threatened(h)); }

	/** Whether this hero is out of time altogether: they can do nothing, and nothing can be done to them, whoever is near. */
	static boolean outOfTime(Hero h) { return h.buff(TimeStasis.class) != null || h.buff(TimekeepersHourglass.timeStasis.class) != null; }

	/**
	 * With friends about who can still act, the floor's clock has to keep its pace. Then only what
	 * holds this hero ends sooner. Called every {@link #WAITING} of a turn, so that the turns left count
	 * down one by one, as fast as they do for a hero who waits alone.
	 */
	static void hurry(Hero h) {
		for (Class<? extends Buff> k : HOLDS) {
			Buff b = h.buff(k);
			if (b != null) ((RtActor) b).spdcoop$rtTime(((RtActor) b).spdcoop$rtTime() - (1 - WAITING));
		}
	}

	/** Seconds a turn lasts for this hero's sake. */
	static float turnSeconds(Hero h) { return fighting(h) ? Balance.get().combatTurn() : 1; }

	/** Whether the hero is in a fight, which everyone slows down for. */
	public static boolean fighting(Hero h) {
		return Dungeon.level != null && (threatened(h) || guarded(h) || inGas(h));
	}

	/** What hits whoever stands in it once a turn. Fire and webs are not gas: they only catch somebody once. */
	private static final List<Class<? extends Blob>> GASES = List.of(ToxicGas.class, CorrosiveGas.class, ParalyticGas.class, ConfusionGas.class, StenchGas.class, Inferno.class, Blizzard.class);

	/**
	 * Whether the hero stands in a gas. There a step takes a turn, so that every tile of it hits them, as in the original. Who is
	 * immune is slowed down too, or the turns that it lasts would take them much further through the gas than there.
	 */
	private static boolean inGas(Hero h) {
		if (((RtHero) h).spdcoop$afk() || h.pos < 0) return false;
		for (Class<? extends Blob> k : GASES) {
			Blob b = Dungeon.level.blobs.get(k);
			if (b != null && b.volume > 0 && b.cur != null && b.cur[h.pos] > 0) return true;
		}
		return false;
	}

	/** Whether the hero is in a room that a sentry guards. There a step takes a turn, or they would be across before it can fire. */
	private static boolean guarded(Hero h) {
		if (((RtHero) h).spdcoop$afk()) return false;
		for (Mob m : Dungeon.level.mobs) if (m instanceof Sentinel s && s.spdcoop$guards(h)) return true;
		return false;
	}

	/**
	 * The enemy whose turns matter most to a fighting hero, or null: the one they are hitting, else the
	 * closest of those after them, else the closest in sight that is awake.
	 */
	public static Mob foe(Hero h) {
		if (!h.isAlive() || !fighting(h)) return null;
		Mob best = null;
		int least = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs) {
			boolean after = after(m, h);
			if (!after && !(threat(m) && m.state != m.SLEEPING && sees(h, m))) continue;
			int rank = Dungeon.level.distance(h.pos, m.pos) + (after ? 0 : 1000);
			if (m.id() == ((RtHero) h).spdcoop$current()) rank = -1;
			if (rank < least || rank == least && m.id() < best.id()) {
				best = m;
				least = rank;
			}
		}
		return best;
	}

	/** Whether an enemy is in this hero's line of sight, or after them from anywhere. Either one is enough. */
	public static boolean threatened(Hero h) {
		if (((RtHero) h).spdcoop$afk()) return false;
		for (Mob m : Dungeon.level.mobs) if (after(m, h) || threat(m) && sees(h, m)) return true;
		return false;
	}

	/** An enemy, asleep or not, but no statue or other thing that only stands there. */
	static boolean threat(Mob m) {
		return m.isAlive() && m.alignment == Char.Alignment.ENEMY && m.state != m.PASSIVE && !resting(m);
	}

	/**
	 * A guardian of the crystal cavern that sleeps, or lies in pieces. The cavern is open and full of them, so with one in
	 * sight nearly always, all the mining there would go at the pace of a fight.
	 */
	private static boolean resting(Mob m) { return m instanceof CrystalGuardian g && (g.state == g.SLEEPING || g.recovering()); }

	private static boolean after(Mob m, Hero h) {
		return threat(m) && m.state == m.HUNTING && m.isTargeting(h);
	}

	/** Really sees: enemies felt through walls, by mind vision for example, are not in the line of sight. */
	static boolean sees(Hero h, Mob m) {
		return h.fieldOfView != null && h.fieldOfView.length == Dungeon.level.length() && h.fieldOfView[m.pos]
				&& m.invisible <= 0 && !h.mindVisionEnemies.contains(m);
	}
}
