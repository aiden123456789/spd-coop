package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import spdcoop.realtime.RtHero;

/**
 * Being helped up by a teammate: who can be, when, and in what state. The rules and most of this code
 * are Aiden's, from the revive mod of pull request 4, fitted to a host that keeps many floors.
 *
 * <p>All of it works on the current floor.
 */
public final class Reviving {
	/** The share of full health a hero gets up with. */
	static final float HEALTH = 1 / 3f;
	/** Turns it takes to help someone up. */
	static final float TURNS = 1f;

	private Reviving() {}

	/**
	 * Takes a hero who has no way left to live out of play. Hunger and the effects that outlast death
	 * stand still from now on; the rest end.
	 */
	public static void fall(Hero hero) {
		if (!Actor.chars().contains(hero)) return; // they left as they lay there, and are back
		Map<Buff, Float> kept = new LinkedHashMap<>();
		for (Buff b : hero.buffs()) {
			if (!outlasts(b)) continue;
			kept.put(b, b.cooldown());
			hero.remove(b); // not detach(), which would also undo what the effect did
		}
		hero.curAction = hero.lastAction = null;
		hero.resting = false;
		hero.destroy();
		if (hero.sprite != null) hero.sprite.die();
		kept.forEach((b, left) -> {
			b.timeToNow();
			b.clearTime();
			Actor.addDelayed(b, left);
			hero.add(b);
		});
		Actor.add(hero); // only so that everything is taken out in one way
		Globals.take(hero);
	}

	private static boolean outlasts(Buff b) { return b.revivePersists || b instanceof Hunger || b instanceof LostInventory; }

	/**
	 * Takes away what got onto a hero after the blow that brought them down. A poison dart, for one, hurts
	 * first and poisons then: that waited on whoever lay there and went on once they were up.
	 */
	static void cleanse(Hero hero) {
		for (Buff b : hero.buffs()) if (!outlasts(b)) b.detach();
	}

	/** Why whoever lies on this cell cannot be helped up now, or null if they can. */
	static String blocked(Level level, int cell) {
		if (level.locked) return "Finish the boss fight first.";
		if (mobInRoom(level, cell)) return "Clear the room first.";
		if (standing(level, cell) < 0) return "There is no space to stand up.";
		return null;
	}

	/** Starts everything up again that death switched off, except what is in a lost backpack. */
	static void wake(Hero hero) {
		Buff.affect(hero, Regeneration.class);
		Buff.affect(hero, Hunger.class);
		boolean lost = hero.buff(LostInventory.class) != null;
		MagicalHolster holster = hero.belongings.getItem(MagicalHolster.class);
		for (Item i : hero.belongings) {
			if (i == null || lost && !i.keptThroughLostInventory()) continue;
			if (i instanceof EquipableItem e && i.isEquipped(hero)) e.activate(hero);
			else if (i instanceof CloakOfShadows c && hero.hasTalent(Talent.LIGHT_CLOAK)) c.activate(hero);
			else if (i instanceof HolyTome t && hero.hasTalent(Talent.LIGHT_READING)) t.activate(hero);
			else if (i instanceof Wand w && holster != null && holster.contains(i)) w.charge(hero, MagicalHolster.HOLSTER_SCALE_FACTOR);
			else if (i instanceof Wand w) w.charge(hero);
			else if (i instanceof MagesStaff s) s.applyWandChargeBuff(hero);
		}
		hero.updateHT(false);
		hero.HP = Math.max(1, Math.round(hero.HT * HEALTH));
	}

	/** The ankh this hero would use, a blessed one if they have it, or null. The same choice as the game's. */
	static Ankh ankh(Hero hero) {
		Ankh found = null;
		for (Ankh i : hero.belongings.getAllItems(Ankh.class)) if (found == null || i.isBlessed()) found = i;
		return found;
	}

	/** What the game does for whoever falls with a blessed ankh. They stand already. */
	static void bless(Hero hero) {
		Ankh ankh = ankh(hero);
		hero.HP = Math.max(1, hero.HT / 4);
		PotionOfHealing.cure(hero);
		Buff.prolong(hero, Invulnerability.class, Invulnerability.DURATION);
		SpellSprite.show(hero, SpellSprite.ANKH);
		Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
		used(hero, ankh);
	}

	private static void used(Hero hero, Ankh ankh) {
		Statistics.ankhsUsed++;
		Catalog.countUse(Ankh.class);
		if (ankh != null) ankh.detach(hero.belongings.backpack);
	}

	/** Nobody has said what to keep for an ankh without a blessing: it is what the window offers, the weapon and the armor. */
	static void keepUsual(Hero hero) {
		used(hero, ankh(hero));
		if (hero.belongings.weapon() != null) hero.belongings.weapon().keptThoughLostInvent = true;
		if (hero.belongings.armor() != null) hero.belongings.armor().keptThoughLostInvent = true;
	}

	/**
	 * Whether an enemy is in the room this cell is in, asleep or not. A cell in a doorway is in both
	 * rooms. Floors that aren't built from rooms, like the boss arenas, count everything up to the
	 * nearest doors.
	 */
	private static boolean mobInRoom(Level level, int cell) {
		boolean[] area = area(level, cell);
		for (Mob m : level.mobs) {
			if (m.isAlive() && m.alignment == Char.Alignment.ENEMY && area[m.pos]) return true;
		}
		return false;
	}

	private static boolean[] area(Level level, int cell) {
		boolean[] area = new boolean[level.length()];
		boolean found = false;
		if (level instanceof RegularLevel r && r.rooms() != null) {
			Point p = level.cellToPoint(cell);
			for (Room room : r.rooms()) {
				if (!covers(room, p)) continue;
				found = true;
				for (int y = room.top; y <= room.bottom; y++) {
					for (int x = room.left; x <= room.right; x++) area[level.pointToCell(new Point(x, y))] = true;
				}
			}
		}
		if (found) return area;
		ArrayDeque<Integer> open = new ArrayDeque<>();
		area[cell] = true;
		open.add(cell);
		while (!open.isEmpty()) {
			int at = open.poll();
			if (at != cell && door(level.map[at])) continue;
			for (int o : PathFinder.NEIGHBOURS8) {
				int n = at + o;
				if (!level.insideMap(n) || area[n] || level.solid[n] && !door(level.map[n])) continue;
				area[n] = true;
				open.add(n);
			}
		}
		return area;
	}

	/** Walls included, so that a doorway belongs to the rooms on both sides. */
	private static boolean covers(Room r, Point p) {
		return p.x >= r.left && p.x <= r.right && p.y >= r.top && p.y <= r.bottom;
	}

	private static boolean door(int terrain) { return terrain == Terrain.DOOR || terrain == Terrain.OPEN_DOOR; }

	/** Where a body comes to rest: where it is, or the nearest floor if that is a hole, holds a chest or has become a wall. */
	static int resting(Level level, int cell) {
		if (free(level, cell)) return cell;
		int best = cell, gap = Integer.MAX_VALUE;
		for (int c = 0; c < level.length(); c++) {
			if (!free(level, c)) continue;
			int d = level.distance(cell, c);
			if (d < gap) { gap = d; best = c; }
		}
		return best;
	}

	private static boolean free(Level level, int cell) {
		Heap h = level.heaps.get(cell);
		return level.passable[cell] && !level.pit[cell] && (h == null || h.type == Heap.Type.HEAP);
	}

	/**
	 * A free cell next to the body, since the helper is standing on it, as far from any fire or gas as
	 * there is. -1 if there is none.
	 */
	static int standing(Level level, int cell) {
		int best = -1, least = Integer.MAX_VALUE;
		for (int o : PathFinder.NEIGHBOURS8) {
			int c = cell + o;
			if (!level.insideMap(c) || !level.passable[c] || level.avoid[c] || level.pit[c] || Actor.findChar(c) != null) continue;
			int harm = 0;
			for (Blob b : level.blobs.values()) {
				if (b.volume == 0 || b.cur == null) continue;
				for (int n : PathFinder.NEIGHBOURS9) if (b.cur[c + n] > 0) harm += n == 0 ? 10 : 1;
			}
			if (harm < least) { least = harm; best = c; }
		}
		return best;
	}

	/** Whether there is anyone on this floor who could help {@code down} up. */
	static boolean friendStanding(Iterable<Hero> heroes, Hero down) {
		for (Hero h : heroes) if (h != down && h.isAlive() && !((RtHero) h).spdcoop$afk()) return true;
		return false;
	}
}
