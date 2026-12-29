package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWard;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import java.util.List;

/**
 * What a cleric does for the heroes around them. Holy weapon and holy ward reach everyone near the one who cast them, for as long as
 * they are near, and as strong as the caster has them. An enemy lit by guiding light can be used by everybody.
 */
public final class HolyShare {
	/** Tiles, counted the way steps are. */
	public static final int REACH = 5;
	/** How far apart the two clocks may be, in turns, before the one that is lent is set again. */
	private static final float SLACK = 0.05f;

	private HolyShare() {}

	/** What {@code HolyBuffMixin} adds to the two effects. */
	public interface Lent {
		/** It comes from a cleric nearby, and not from this hero's own spell. */
		boolean spdcoop$lent();
		/** A paladin is behind it. */
		boolean spdcoop$strong();
		void spdcoop$lend(boolean lent, boolean strong);
		void spdcoop$left(float turns);
	}

	/** What {@code IlluminatedMixin} adds: who lit this enemy, as they were then. */
	public interface Lit {
		boolean spdcoop$byCleric();
		boolean spdcoop$byPriest();
		int spdcoop$by();
		int spdcoop$level();
		/** Points in the talent Searing Light. */
		int spdcoop$searing();
	}

	// ---- holy weapon and holy ward

	/** Called on every beat of a floor with several heroes, before anyone acts. */
	static void frame(List<Hero> heroes) {
		for (Hero h : heroes) {
			share(heroes, h, HolyWeapon.HolyWepBuff.class);
			share(heroes, h, HolyWard.HolyArmBuff.class);
		}
	}

	private static <T extends FlavourBuff> void share(List<Hero> heroes, Hero to, Class<T> what) {
		T best = null;
		boolean strong = false;
		if (to.isAlive()) for (Hero from : heroes) {
			T theirs = from == to || !from.isAlive() || Dungeon.level.distance(from.pos, to.pos) > REACH ? null : own(from, what);
			if (theirs == null) continue;
			boolean paladin = from.subClass == HeroSubClass.PALADIN;
			if (best == null || paladin && !strong || paladin == strong && theirs.cooldown() > best.cooldown()) best = theirs;
			strong |= paladin;
		}
		T has = to.buff(what);
		if (has != null && !((Lent) has).spdcoop$lent()) {
			((Lent) has).spdcoop$lend(false, strong); // their own spell, which a paladin nearby makes stronger
			return;
		}
		if (best == null) {
			if (has != null) RealTime.about(to, has::detach);
			return;
		}
		if (has == null) RealTime.about(to, () -> Buff.affect(to, what));
		has = to.buff(what);
		if (has == null) return; // immune
		((Lent) has).spdcoop$lend(true, strong);
		if (Math.abs(has.cooldown() - best.cooldown()) > SLACK) ((Lent) has).spdcoop$left(best.cooldown());
	}

	private static <T extends FlavourBuff> T own(Hero h, Class<T> what) {
		T b = h.buff(what);
		return b == null || ((Lent) b).spdcoop$lent() ? null : b;
	}

	/** Before the hero casts it: their own spell takes the place of a lent one, instead of adding to it. */
	public static void replace(Hero h, Class<? extends Buff> what) {
		if (h.buff(what) instanceof Lent b && b.spdcoop$lent()) ((Buff) b).detach();
	}

	/** The subclass that decides how strong the effect is on this hero. */
	public static HeroSubClass strength(Hero h, Class<? extends Buff> what) {
		if (!(h.buff(what) instanceof Lent b)) return h.subClass;
		return b.spdcoop$strong() ? HeroSubClass.PALADIN : b.spdcoop$lent() ? HeroSubClass.NONE : h.subClass;
	}

	/** And the one that decides whether their enchantment or glyph stays: a lent effect never takes it away. */
	public static HeroSubClass keeps(Hero h, Class<? extends Buff> what) {
		return h.buff(what) instanceof Lent b && b.spdcoop$lent() ? HeroSubClass.PALADIN : h.subClass;
	}

	// ---- guiding light

	/** The light that the attack under way has used up. */
	private static Lit used;

	/** A blow lands on an enemy that is lit, which puts the light out. */
	public static void struck(Char by, GuidingLight.Illuminated light) {
		Char enemy = light.target;
		used = (Lit) light;
		light.detach();
		boolean itself = by != Dungeon.hero && Dungeon.hero.subClass == HeroSubClass.PRIEST; // the rules see to that
		if (used.spdcoop$byPriest() && by.id() != used.spdcoop$by() && !itself) flare(enemy, used);
	}

	/** Points in Searing Light that count for this blow: the attacker's own, or those of the cleric who lit the enemy. */
	public static int searing(int own) { return used == null || !used.spdcoop$byCleric() ? own : Math.max(own, used.spdcoop$searing()); }

	/** Somebody's wand or artifact works on this creature. A priest's own is in the rules already. */
	public static void touched(Char target) {
		if (Dungeon.hero == null || Dungeon.hero.subClass == HeroSubClass.PRIEST) return;
		GuidingLight.Illuminated light = target.buff(GuidingLight.Illuminated.class);
		if (light == null || !((Lit) light).spdcoop$byPriest()) return;
		light.detach();
		flare(target, (Lit) light);
	}

	private static void flare(Char enemy, Lit light) { enemy.damage(5 + light.spdcoop$level(), GuidingLight.INSTANCE); }

	/** Whether several may play here, in the window or on the host. */
	public static boolean together() { return RealTime.replica != null || RealTime.inRoom(); }
}
