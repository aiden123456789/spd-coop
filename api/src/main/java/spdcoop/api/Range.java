package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WarScythe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sickle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gauntlet;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gloves;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sai;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Mace;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HandAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BattleAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WarHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Cudgel;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Glaive;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Katana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rapier;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;

/**
 * How far what is being aimed can go, so that it locks on to nobody it cannot hit. The rules say no to those anyway. A host
 * sends the number, and each window works out for itself who is near enough at any moment.
 */
public final class Range {
	/** The lowest of these numbers. Others in {@code Question.usable} are below. */
	public static final int CODE = 10_000;
	private static final int KIND = 1000;
	/** An attack with the weapon in hand (0) or the second one (1), one that needs a gap, and a leap at somebody. */
	private static final int REACH = 0, SPIKE = 1, LUNGE = 2;
	/** So many tiles, an attack or so many tiles. */
	private static final int TILES = 3, REACH_OR_TILES = 4;

	private static CellSelector.Listener asking;
	private static int code;

	private Range() {}

	private static int code(int kind, int n) { return CODE + kind * KIND + n; }

	/** An attack. */
	public static int reach() { return code(REACH, 0); }
	/** So many tiles, and for 0 nobody: it is meant for a place. */
	public static int tiles(int n) { return code(TILES, n); }

	/** The ability of this weapon of a duelist. */
	public static int of(Hero h, MeleeWeapon w) {
		return code(w instanceof Rapier || w instanceof Katana ? LUNGE : w instanceof Spear || w instanceof Glaive ? SPIKE : REACH, w == h.belongings.secondWep() ? 1 : 0);
	}

	/** Whether that one is not aimed at all, but held ready for whoever comes into its reach: a lunge, a spike, a combo strike, a harvest and a heavy blow. */
	public static boolean held(Item i) {
		return i instanceof Rapier || i instanceof Katana || i instanceof Spear || i instanceof Glaive || strikes(i) || i instanceof Sickle || i instanceof WarScythe || blows(i);
	}

	/** A heavy blow. */
	private static boolean blows(Item i) {
		return i instanceof Mace || i instanceof HandAxe || i instanceof BattleAxe || i instanceof WarHammer || i instanceof Cudgel;
	}

	/** A combo strike, which is the stronger the more she has hit just before. */
	public static boolean strikes(Item i) { return i instanceof Sai || i instanceof Gloves || i instanceof Gauntlet; }

	/** A move of a combo, which leaps with the right talent. */
	public static int of(Combo c, Hero h) { return code(REACH_OR_TILES, h.pointsInTalent(Talent.ENHANCED_COMBO) < 3 ? 0 : 1 + c.getComboCount() / 3); }

	public static CellSelector.Listener ask(CellSelector.Listener l, int how) {
		asking = l;
		code = how;
		return l;
	}

	public static boolean wants(CellSelector.Listener l) { return l != null && l == asking; }
	public static int code() { return code; }

	/** Whether what this selector asks for can go for that one, as far as is known. */
	public static boolean fits(CellSelector s, Char c) { return s == null || !wants(s.listener) || fits(code, c); }

	/** Whether that one is within it for the current hero. */
	public static boolean fits(int how, Char c) {
		Hero h = Dungeon.hero;
		int n = (how - CODE) % KIND, d = Dungeon.level.distance(h.pos, c.pos);
		return switch ((how - CODE) / KIND) {
			case REACH -> attack(h, c, n == 1);
			case SPIKE -> d > 1 && attack(h, c, n == 1);
			case LUNGE -> d > 1 && d - 1 <= reachOf(h, n == 1 ? h.belongings.secondWep() : h.belongings.weapon());
			case TILES -> d <= n;
			case REACH_OR_TILES -> d <= n || attack(h, c, false);
			default -> true; // from a newer host
		};
	}

	private static int reachOf(Hero h, KindOfWeapon w) { return w instanceof Weapon x ? x.reachFactor(h) : 1; }

	private static boolean attack(Hero h, Char c, boolean second) {
		Belongings b = h.belongings;
		KindOfWeapon was = b.abilityWeapon;
		if (second) b.abilityWeapon = b.secondWep();
		try {
			return h.canAttack(c);
		} finally {
			b.abilityWeapon = was;
		}
	}
}
