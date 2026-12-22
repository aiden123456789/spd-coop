package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.connection.ConnectionRoom;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Rect;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import spdcoop.api.Balance;

/**
 * How long a step takes. With no enemy in the hero's room or hallway everyone walks at the quick
 * real-time pace. With one there, a step takes a turn, like an attack, so a fight goes turn by
 * turn and leaves time to think. The clock itself runs a little quicker then: see {@link RealTime#turnSeconds}.
 */
public final class Pace {
	private Pace() {}

	/** Turns one of the hero's steps takes at normal speed. */
	public static float heroStep(Hero h) {
		return fighting(h) ? Balance.get().heroAttack() : Balance.get().heroStep();
	}

	/** Turns one of this creature's steps takes at normal speed. Easy gives enemies a third of the turns, steps included. */
	public static float mobStep(Mob m) {
		for (Hero h : RealTime.heroes.get()) {
			if (!h.isAlive() || !fighting(h) || !area(Dungeon.level, h.pos)[m.pos]) continue;
			return m.alignment == Char.Alignment.ENEMY ? Balance.get().enemyAttack(Settings.difficulty()) : Balance.get().heroAttack();
		}
		return Balance.get().enemyStep();
	}

	/** Whether an enemy, asleep or not, shares the hero's room or hallway. Things that only stand there don't count. */
	public static boolean fighting(Hero h) {
		Level level = Dungeon.level;
		if (level == null) return false;
		boolean[] area = null;
		for (Mob m : level.mobs) {
			if (!m.isAlive() || m.alignment != Char.Alignment.ENEMY || m.state == m.PASSIVE) continue;
			if (area == null) area = area(level, h.pos);
			if (area[m.pos]) return true;
		}
		return false;
	}

	/**
	 * The room or hallway around a cell. A doorway is part of both sides. Rooms opened up into one
	 * count as one, and so do the pieces of a hallway. Floors that aren't built from rooms, like the
	 * boss arenas, reach as far as the nearest doors.
	 */
	static boolean[] area(Level level, int cell) {
		boolean[] area = new boolean[level.length()];
		List<Room> found = new ArrayList<>();
		if (level instanceof RegularLevel r && r.rooms() != null) {
			List<Room> all = r.rooms();
			Point p = level.cellToPoint(cell);
			for (Room room : all) if (p.x >= room.left && p.x <= room.right && p.y >= room.top && p.y <= room.bottom) found.add(room);
			for (int i = 0; i < found.size(); i++) {
				for (Room room : all) if (!found.contains(room) && open(level, found.get(i), room)) found.add(room);
			}
		}
		for (Room room : found) {
			for (int y = room.top; y <= room.bottom; y++) {
				for (int x = room.left; x <= room.right; x++) area[x + y * level.width()] = true;
			}
		}
		if (!found.isEmpty()) return area;
		ArrayDeque<Integer> next = new ArrayDeque<>();
		area[cell] = true;
		next.add(cell);
		while (!next.isEmpty()) {
			int at = next.poll();
			if (at != cell && door(level.map[at])) continue;
			for (int o : PathFinder.NEIGHBOURS8) {
				int n = at + o;
				if (!level.insideMap(n) || area[n] || level.solid[n] && !door(level.map[n])) continue;
				area[n] = true;
				next.add(n);
			}
		}
		return area;
	}

	/** Whether the wall between two rooms is gone. One gap is only a doorway, except between two pieces of hallway. */
	private static boolean open(Level level, Room a, Room b) {
		Rect wall = a.intersect(b);
		int gaps = 0;
		for (int y = wall.top; y <= wall.bottom; y++) {
			for (int x = wall.left; x <= wall.right; x++) {
				int c = x + y * level.width();
				if (level.passable[c] && !door(level.map[c])) gaps++;
			}
		}
		return gaps >= (a instanceof ConnectionRoom && b instanceof ConnectionRoom ? 1 : 2);
	}

	private static boolean door(int terrain) { return terrain == Terrain.DOOR || terrain == Terrain.OPEN_DOOR; }
}
