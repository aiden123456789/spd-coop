package spdcoop.revive;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Being downed and being helped up. A hero who dies while a teammate is alive on the same floor
 * does not end the run: they lie where they fell, with everything they carried. A teammate who
 * steps onto them on purpose helps them up, once the room is clear and any boss fight is over.
 * When nobody is left standing, the game's own game over follows.
 *
 * <p>Nothing here needs a window, so a server can call it.
 */
public final class Revive {
	/** The share of full health a hero gets up with. */
	public static final float HEALTH = 1 / 3f;
	/** Turns it takes to help someone up. */
	public static final float TURNS = 1f;

	private static final Set<Hero> DOWN = Collections.newSetFromMap(new WeakHashMap<>());

	private Revive() {}

	public static boolean isDown(Hero hero) { return hero != null && DOWN.contains(hero); }

	/** Called when a hero is out of ways to live. False if there is nobody to help, so the run ends as usual. */
	public static boolean fall(Hero hero) {
		if (isDown(hero)) return true;
		if (Dungeon.level == null || !teammateStanding(hero)) return false;
		DOWN.add(hero);
		Fallen body = new Fallen();
		body.hero = hero;
		for (Buff b : hero.buffs()) {
			if (!b.revivePersists && !(b instanceof Hunger) && !(b instanceof LostInventory)) continue;
			body.kept.put(b, b.cooldown());
			hero.remove(b); // not detach(), which would also undo what the effect did
		}
		hero.curAction = null;
		hero.lastAction = null;
		hero.resting = false;
		hero.next();
		hero.destroy();
		if (hero.sprite != null) hero.sprite.die();
		Heap heap = Dungeon.level.drop(body, resting(Dungeon.level, hero.pos));
		if (heap.sprite != null) heap.sprite.drop();
		return true;
	}

	private static boolean teammateStanding(Hero hero) {
		for (Char c : Actor.chars()) if (c != hero && c instanceof Hero h && h.isAlive()) return true;
		return false;
	}

	/** The body on this cell, or null. */
	public static Fallen at(int cell) {
		Heap heap = Dungeon.level.heaps.get(cell);
		return heap != null && heap.peek() instanceof Fallen f && f.hero != null ? f : null;
	}

	/** Why the body on this cell can't be helped up now, or null if it can. */
	public static String blocked(int cell) {
		if (Dungeon.level.locked) return "Finish the boss fight first.";
		if (mobInRoom(Dungeon.level, cell)) return "Clear the room first.";
		if (standing(Dungeon.level, cell) < 0) return "There is no space to stand up.";
		return null;
	}

	/** Helps up whoever lies under {@code helper}. Null if it worked, otherwise why not. */
	public static String help(Hero helper) {
		Fallen body = at(helper.pos);
		if (body == null) return "Nobody is down here.";
		String why = blocked(helper.pos);
		if (why != null) return why;
		int cell = standing(Dungeon.level, helper.pos);
		Dungeon.level.heaps.get(helper.pos).pickUp();
		rise(body, cell);
		helper.spendAndNext(TURNS);
		return null;
	}

	private static void rise(Fallen body, int cell) {
		Hero hero = body.hero;
		DOWN.remove(hero);
		hero.pos = cell;
		if (hero.fieldOfView == null || hero.fieldOfView.length != Dungeon.level.length()) {
			hero.fieldOfView = new boolean[Dungeon.level.length()];
		}
		hero.HP = 1;
		// The hero's own clock stopped when they fell. Start it from now, not from back then.
		hero.timeToNow();
		hero.clearTime();
		Actor.add(hero);
		body.kept.forEach((b, left) -> {
			b.timeToNow();
			b.clearTime();
			Actor.addDelayed(b, left);
			hero.add(b);
		});
		Buff.affect(hero, Regeneration.class);
		Buff.affect(hero, Hunger.class);
		wake(hero);
		hero.updateHT(false);
		hero.HP = Math.max(1, Math.round(hero.HT * HEALTH));
		if (hero.sprite != null) {
			hero.sprite.place(cell);
			hero.sprite.idle();
		}
		Dungeon.level.occupyCell(hero);
	}

	/** Death switched off everything that recharges or works while worn. The same list as {@link com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack}. */
	private static void wake(Hero hero) {
		boolean lost = hero.buff(LostInventory.class) != null;
		MagicalHolster holster = hero.belongings.getItem(MagicalHolster.class);
		for (Item i : hero.belongings) {
			if (lost && !i.keptThroughLostInventory()) continue;
			if (i instanceof EquipableItem e && i.isEquipped(hero)) e.activate(hero);
			else if (i instanceof CloakOfShadows c && hero.hasTalent(Talent.LIGHT_CLOAK)) c.activate(hero);
			else if (i instanceof HolyTome t && hero.hasTalent(Talent.LIGHT_READING)) t.activate(hero);
			else if (i instanceof Wand w && holster != null && holster.contains(i)) w.charge(hero, MagicalHolster.HOLSTER_SCALE_FACTOR);
			else if (i instanceof Wand w) w.charge(hero);
			else if (i instanceof MagesStaff s) s.applyWandChargeBuff(hero);
		}
	}

	// ---- where

	/**
	 * Whether an enemy is in the room this cell is in, asleep or not. A cell in a doorway is in both
	 * rooms. Floors that aren't built from rooms, like the boss arenas, count everything up to the
	 * nearest doors.
	 */
	static boolean mobInRoom(Level level, int cell) {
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

	/** Where a body comes to rest: where they fell, or the nearest floor if that is a hole or holds a chest. */
	private static int resting(Level level, int cell) {
		int best = cell, gap = Integer.MAX_VALUE;
		for (int c = 0; c < level.length(); c++) {
			if (!level.passable[c] || level.pit[c]) continue;
			Heap h = level.heaps.get(c);
			if (h != null && h.type != Heap.Type.HEAP) continue;
			int d = level.distance(cell, c);
			if (d < gap) { gap = d; best = c; }
		}
		return best;
	}

	/**
	 * A free cell next to the body, since the helper is standing on it, as far from any fire or gas as
	 * there is. -1 if there is none.
	 */
	private static int standing(Level level, int cell) {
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
}
