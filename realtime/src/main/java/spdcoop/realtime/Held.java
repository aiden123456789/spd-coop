package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import spdcoop.api.StepAim;

/**
 * For whom time stands still while a hero with friends on the floor picks a place to jump to ({@link StepAim}): the hero, the enemies in
 * their sight, and every friend who sees one of those, or they could strike at what cannot strike back. Whoever is held must not be hurt
 * either, so an enemy who sees them, or whom they see, is held as well. The rest of the floor goes on, and without an enemy about that is
 * all of it. Alone on a floor everything stops, as there is nobody to wait. With {@link LethalHaste} the hero walks meanwhile, and there it is the
 * same alone.
 */
final class Held {
	private Held() {}

	/** Looked up again at every step, so that an enemy who walks into sight stops there. The hero's own sight stays that of where they stand. */
	static Set<Char> find(List<Hero> living) {
		if (living.stream().noneMatch(h -> StepAim.still(h) || LethalHaste.on(h))) return Set.of();
		Set<Char> held = Collections.newSetFromMap(new IdentityHashMap<>());
		for (Hero h : living) if (StepAim.still(h) || LethalHaste.on(h)) held.add(h);
		for (boolean more = true; more; ) {
			more = false;
			for (Mob m : Dungeon.level.mobs) {
				if (held.contains(m) || !m.isAlive()) continue;
				if (Pace.threat(m) ? meets(held, m) : m.alignment == Char.Alignment.ALLY && seesFoe(m, held)) more |= held.add(m);
			}
			for (Hero h : living) if (!held.contains(h) && seesFoe(h, held)) more |= held.add(h);
		}
		// Whoever walks on with nobody about to wait for them has nothing of it.
		if (living.stream().noneMatch(StepAim::still) && held.stream().noneMatch(c -> c instanceof Mob)) return Set.of();
		return held;
	}

	/** Whether this one of them does nothing. Who walks in stopped time does, and only nothing happens to them. */
	static boolean waits(Set<Char> held, Char c) { return held.contains(c) && !(c instanceof Hero h && LethalHaste.on(h) && !StepAim.still(h)); }

	/** Whether this enemy and one of our side who is held see each other, or one of them the other. */
	private static boolean meets(Set<Char> held, Mob enemy) {
		for (Char c : held) if (c.alignment == Char.Alignment.ALLY && (sees(c, enemy) || sees(enemy, c))) return true;
		return false;
	}

	private static boolean seesFoe(Char c, Set<Char> held) {
		for (Char m : held) if (m.alignment == Char.Alignment.ENEMY && sees(c, m)) return true;
		return false;
	}

	private static boolean sees(Char c, Char other) {
		if (c instanceof Hero h && other instanceof Mob m) return Pace.sees(h, m);
		return c.fieldOfView != null && c.fieldOfView.length == Dungeon.level.length() && c.fieldOfView[other.pos] && other.invisible <= 0;
	}

	/** Whether this is one of those, something on them, or a gas they stand in. */
	static boolean holds(Set<Char> held, Actor a) {
		if (held.isEmpty()) return false;
		if (a instanceof Char c) return waits(held, c);
		if (a instanceof Buff b) return b.target != null && held.contains(b.target);
		if (a instanceof Blob b && b.volume > 0 && b.cur != null) for (Char c : held) if (b.cur[c.pos] > 0) return true;
		return false;
	}

	/** The floor's clock went on by {@code world} turns and {@code real} seconds, and this one's did not: what it has to wait for is as far away as before. */
	static void skip(Actor a, float world, float real) {
		RtActor r = (RtActor) a;
		r.spdcoop$rtTime(r.spdcoop$rtTime() + world);
		r.spdcoop$parkedAt(r.spdcoop$parkedAt() + real);
		if (a instanceof Mob) {
			RtMob m = (RtMob) a;
			m.spdcoop$gate().move(world);
			m.spdcoop$turn().set(m.spdcoop$turn().from() + world, m.spdcoop$turn().until() + world);
			m.spdcoop$lastTurn(m.spdcoop$lastTurn() + world);
		} else if (a instanceof Hero) {
			RtHero h = (RtHero) a;
			h.spdcoop$weapon().move(world);
			h.spdcoop$waitsFor(h.spdcoop$waitsFor() + world);
			h.spdcoop$freeAt(h.spdcoop$freeAt() + world);
			h.spdcoop$busyUntil(h.spdcoop$bodyUntil() + real);
			h.spdcoop$turn().set(h.spdcoop$turn().from() + real, h.spdcoop$turn().until() + real);
		}
	}
}
