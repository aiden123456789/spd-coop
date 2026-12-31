package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.PowerOfMany;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.AuraOfProtection;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.BeamingRay;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.LifeLinkSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import java.util.HashSet;
import java.util.Map;
import java.util.WeakHashMap;
import spdcoop.api.Players;

/**
 * Whose summons and whose spells these are, on a host. The game has one hero, so an ally follows "the hero", a spell that is
 * over pays "the hero", and there is one hawk. With several of them each ally and each effect belongs to who made it.
 */
public final class Owners {
	/** By creature or effect, the id of the hero. */
	private static final Map<Actor, Integer> BY = new WeakHashMap<>();

	private Owners() {}

	/** An ally comes into being while the rules are about its hero. */
	public static void made(Mob m) { if (m.alignment == Char.Alignment.ALLY) by(m); }

	/** An effect has begun. One that wins a creature over makes it an ally of that hero. A creature that is only being loaded says itself whose it is. */
	public static void attached(Buff b) {
		if (!Actor.chars().contains(b.target)) return;
		by(b);
		if (b instanceof AllyBuff) by(b.target);
	}

	private static void by(Actor a) { if (RealTime.inRoom() && Dungeon.hero != null) BY.putIfAbsent(a, Dungeon.hero.id()); }

	/** From now on it is the current hero's, whosever it was. */
	public static void claim(Actor a) { if (RealTime.inRoom() && Dungeon.hero != null) BY.put(a, Dungeon.hero.id()); }

	/** The hero's id, or 0 if nobody knows. */
	public static int id(Actor a) { return a == null ? 0 : BY.getOrDefault(a, 0); }

	public static void restore(Mob m, int id) { if (id != 0) BY.put(m, id); }

	/** The hero, or null if nobody knows or they are not on this floor. */
	public static Hero of(Actor a) {
		int id = id(a);
		if (id != 0) for (Hero h : Players.here.get()) if (h.id() == id) return h;
		return null;
	}

	/** Whether this ally counts as the current hero's: nobody else has called it. */
	private static boolean mine(Actor a) { return Dungeon.hero == null || id(a) == 0 || id(a) == Dungeon.hero.id(); }

	/** Without the allies of the others. The game looks through these for the one hawk there can be. */
	public static HashSet<Char> mine(HashSet<Char> all) {
		all.removeIf(c -> !(c instanceof Hero) && !mine(c));
		return all;
	}

	/** The same for creatures of a floor, whose own set stays as it is. */
	public static HashSet<Mob> mineOf(HashSet<Mob> all) {
		HashSet<Mob> out = new HashSet<>(all);
		out.removeIf(m -> !mine(m));
		return out;
	}

	/** Without those whom another cleric has given the Power of Many. */
	public static HashSet<Char> powered(HashSet<Char> all) {
		all.removeIf(Owners::othersPower);
		return all;
	}

	/** Whether another cleric has given this one the Power of Many. */
	public static boolean othersPower(Char c) {
		PowerOfMany.PowerBuff power = c.buff(PowerOfMany.PowerBuff.class);
		return power != null && !mine(id(power) != 0 ? power : c);
	}

	// ---- the aura of protection

	private static boolean covers(Hero h, Char c) {
		return h.isAlive() && h.alignment == c.alignment && h.buff(AuraOfProtection.AuraBuff.class) != null
				&& (Dungeon.level.distance(c.pos, h.pos) <= 2 || c.buff(LifeLinkSpell.LifeLinkSpellBuff.class) != null);
	}

	/** The paladin whose aura this character stands in, the strongest if there are several, or null. */
	public static Hero aura(Char c) {
		if (!RealTime.inRoom() || Dungeon.level == null || Dungeon.hero == null) return null;
		Hero best = null;
		for (Hero h : Players.here.get()) if (covers(h, c) && (best == null || points(h) > points(best))) best = h;
		return best;
	}

	/** Whether the rules see to that aura themselves while they are about this hero, who is the only one they ask. */
	public static boolean seen(Hero about, Char c) { return about != null && covers(about, c); }

	/** Who a character answers a blow as: a hero as themselves, an ally with the talents of its own hero. Null for all others. */
	public static Hero behind(Char c) { return !RealTime.inRoom() ? null : c instanceof Hero h ? h : c.alignment == Char.Alignment.ALLY ? of(c) : null; }

	private static int points(Hero h) { return h.pointsInTalent(Talent.AURA_OF_PROTECTION); }

	/** Beaming Ray makes the blows of an empowered friend stronger by the talent of the cleric, not by their own. */
	public static int beaming(int damage, Char by, Char enemy) {
		BeamingRay.BeamingRayBoost boost = by.buff(BeamingRay.BeamingRayBoost.class);
		if (!RealTime.inRoom() || boost == null || boost.object != enemy.id() || Dungeon.hero == null) return damage;
		Hero cleric = empowers(by);
		if (cleric == null || cleric == Dungeon.hero) return damage;
		return Math.round(damage * (1.3f + 0.05f * cleric.pointsInTalent(Talent.BEAMING_RAY)) / (1.3f + 0.05f * Dungeon.hero.pointsInTalent(Talent.BEAMING_RAY)));
	}

	/** The cleric who has given this one the Power of Many, or null. */
	public static Hero empowers(Char c) {
		Hero cleric = of(c.buff(PowerOfMany.PowerBuff.class));
		return cleric != null || c instanceof Hero ? cleric : of(c);
	}

	/** What is left of a blow for this character, after an aura that the rules overlook. */
	public static int lessened(int damage, Char c) {
		Hero paladin = seen(Dungeon.hero, c) ? null : aura(c);
		return paladin == null ? damage : Math.round(damage * (0.9f - 0.1f * points(paladin)));
	}
}
