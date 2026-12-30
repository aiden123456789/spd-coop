package spdcoop.shopkeeper;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ShopRoom;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import java.util.ArrayList;
import java.util.List;
import spdcoop.api.Players;
import spdcoop.shopkeeper.mixin.CityBossAccess;

/**
 * The door of a shop whose keeper fights: it goes up in smoke and there is a wall, until he is dead or no living hero is left
 * inside. The imp on floor 20 trades in an open hall, which has no door.
 */
final class ShopDoor {
	private static final String HOME = "home", CELLS = "door_cells", TERRAIN = "door_terrain";

	/** Where he stood when the fight began. */
	private int home = -1;
	/** The walls that were a door, and what was there. */
	private int[] cells = {}, terrain = {};

	void home(int cell) { home = cell; }
	int home() { return home; }

	/** The shop this cell is in, or null. A doorway is not inside. */
	static Room shop(int cell) {
		Room r = null;
		if (cell < 0) return null;
		if (Dungeon.level instanceof RegularLevel l) r = l.room(cell);
		else if (Dungeon.level instanceof CityBossLevel l) r = ((CityBossAccess) l).spdcoop$shop();
		return r instanceof ShopRoom && r.inside(Dungeon.level.cellToPoint(cell)) ? r : null;
	}

	boolean shut() { return cells.length > 0; }

	/** Whether a hero who can still fight is in the shop. */
	boolean anyoneInside() {
		Room shop = shop(home);
		if (shop == null) return false;
		for (Hero h : Players.here.get()) if (h.isAlive() && shop.inside(Dungeon.level.cellToPoint(h.pos))) return true;
		return false;
	}

	/** The ways into the shop: its door, or the ashes of it. */
	List<Integer> ways() {
		List<Integer> out = new ArrayList<>();
		if (!(Dungeon.level instanceof RegularLevel) || !(shop(home) instanceof ShopRoom shop)) return out;
		for (int y = shop.top; y <= shop.bottom; y++) {
			for (int x = shop.left; x <= shop.right; x++) {
				if (x != shop.left && x != shop.right && y != shop.top && y != shop.bottom) continue;
				int cell = x + y * Dungeon.level.width();
				if (Dungeon.level.insideMap(cell) && (Dungeon.level.passable[cell] || Dungeon.level.map[cell] == Terrain.DOOR)) out.add(cell);
			}
		}
		return out;
	}

	/** Makes a wall of it. False if someone is in the way, also someone who has fallen: nobody may end up in the wall. */
	boolean close() {
		List<Integer> ways = ways();
		if (shut() || ways.isEmpty()) return true;
		for (int cell : ways) {
			if (Actor.findChar(cell) != null) return false;
			for (Hero h : Players.here.get()) if (h.pos == cell) return false;
		}
		cells = ways.stream().mapToInt(i -> i).toArray();
		terrain = ways.stream().mapToInt(i -> Dungeon.level.map[i] == Terrain.OPEN_DOOR ? Terrain.DOOR : Dungeon.level.map[i]).toArray();
		for (int cell : cells) turnInto(cell, Terrain.WALL);
		look();
		return true;
	}

	void open() {
		if (!shut()) return;
		for (int i = 0; i < cells.length; i++) turnInto(cells[i], terrain[i]);
		cells = terrain = new int[0];
		look();
	}

	private static void turnInto(int cell, int what) {
		Level.set(cell, what);
		GameScene.updateMap(cell);
		CellEmitter.get(cell).burst(Speck.factory(Speck.WOOL), 10);
		CellEmitter.get(cell).start(Speck.factory(Speck.STEAM), 0.05f, 10);
		Sample.INSTANCE.play(Assets.Sounds.PUFF);
	}

	private static void look() {
		for (Hero h : Players.here.get()) if (h.isAlive()) Players.as.accept(h, Dungeon::observe);
	}

	void store(Bundle b) {
		b.put(HOME, home);
		b.put(CELLS, cells);
		b.put(TERRAIN, terrain);
	}

	void restore(Bundle b) {
		if (!b.contains(HOME)) return; // from before he had a door to close
		home = b.getInt(HOME);
		cells = b.getIntArray(CELLS);
		terrain = b.getIntArray(TERRAIN);
	}
}
