package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;

/** Who hurt whom, for showing with their turn. Only strikes, shots and spells count: poison and fire are nobody's turn. */
public final class Hits {
	public record Hit(int by, int damage, float real) {}

	private Hits() {}

	/** {@code hurt} just lost this much to {@code src}, armour and all taken off. */
	public static void dealt(Char hurt, Object src, int damage, int icon) {
		if (!RealTime.active() || damage <= 0) return;
		Char by = attacker(hurt, src);
		if (by == null || by == hurt) return;
		RealTime.hit(new Hit(by.id(), damage, RealTime.real()));
		Acts.hit(by, hurt, damage, icon);
	}

	private static Char attacker(Char hurt, Object src) {
		if (src instanceof Char c) return c;
		if (src instanceof Wand) return Dungeon.hero;
		// Spells of enemies are little classes inside the enemy's own.
		Class<?> of = src.getClass().getEnclosingClass();
		if (of == null || src instanceof Buff || !Mob.class.isAssignableFrom(of)) return null;
		Mob best = null;
		for (Mob m : Dungeon.level.mobs)
			if (of.isInstance(m) && m.isAlive() && (best == null || Dungeon.level.distance(m.pos, hurt.pos) < Dungeon.level.distance(best.pos, hurt.pos))) best = m;
		return best;
	}
}
