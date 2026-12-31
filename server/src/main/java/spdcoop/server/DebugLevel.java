package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BlazingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ConfusionTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.CorrosionTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.CursingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisintegrationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlashingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlockTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.FrostTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GeyserTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrimTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.OozeTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ShockingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.StormTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TeleportationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ToxicTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WarpingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WeakeningTrap;
import com.watabou.utils.Reflection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The first floor of the {@link DebugRoom}. The hall in the north-west is where everybody starts, and a door leads
 * from there to the arena, where enemies are put. South of the hall is a garden, east of the arena are the traps,
 * south of it a corridor of doors, and along the bottom the store with every item. The stairs lead to a floor 2 like any other.
 */
public final class DebugLevel extends Level {
	static final int WIDTH = 45, HEIGHT = 42;
	private static final int START = at(8, 7);

	private static final List<Class<? extends Trap>> TRAPS = List.of(AlarmTrap.class, BlazingTrap.class, BurningTrap.class, ChillingTrap.class, ConfusionTrap.class,
			CorrosionTrap.class, CursingTrap.class, DisarmingTrap.class, DisintegrationTrap.class, ExplosiveTrap.class, FlashingTrap.class, FlockTrap.class,
			FrostTrap.class, GeyserTrap.class, GrimTrap.class, GrippingTrap.class, OozeTrap.class, PitfallTrap.class, PoisonDartTrap.class, ShockingTrap.class,
			StormTrap.class, TeleportationTrap.class, ToxicTrap.class, WarpingTrap.class, WeakeningTrap.class);

	{
		color1 = 0x48763c;
		color2 = 0x59994a;
	}

	private static int at(int x, int y) { return x + y * WIDTH; }

	@Override public String tilesTex() { return Assets.Environment.TILES_SEWERS; }
	@Override public String waterTex() { return Assets.Environment.WATER_SEWERS; }

	private void room(int left, int top, int right, int bottom) { Painter.fill(this, left, top, right - left + 1, bottom - top + 1, Terrain.EMPTY); }
	private void put(int terrain, int x, int y) { map[at(x, y)] = terrain; }

	@Override
	protected boolean build() {
		setSize(WIDTH, HEIGHT);

		// the hall: an alchemy pot, a place to sit out of sight, and the way down
		room(2, 2, 14, 12);
		put(Terrain.ALCHEMY, 3, 3);
		put(Terrain.PEDESTAL, 5, 3);
		for (int x : new int[] {4, 12}) put(Terrain.STATUE, x, 10);
		put(Terrain.EXIT, 13, 3);
		transitions.add(new LevelTransition(this, START, LevelTransition.Type.REGULAR_ENTRANCE));
		transitions.add(new LevelTransition(this, at(13, 3), LevelTransition.Type.REGULAR_EXIT));
		put(Terrain.DOOR, 15, 7);

		// the arena: open, with four pillars and some water and grass at the edges
		room(16, 2, 34, 16);
		for (int x : new int[] {20, 30}) for (int y : new int[] {5, 13}) put(Terrain.WALL, x, y);
		for (int x = 17; x <= 19; x++) for (int y = 14; y <= 16; y++) put(Terrain.WATER, x, y);
		for (int x = 31; x <= 33; x++) for (int y = 14; y <= 16; y++) put(Terrain.HIGH_GRASS, x, y);

		// the garden: grass, tall grass to hide in, water, a chasm, things that burn, and a bed for the plants
		put(Terrain.DOOR, 8, 13);
		room(2, 14, 14, 24);
		for (int y = 14; y <= 18; y++) for (int x = 2; x <= 6; x++) put(x < 4 ? Terrain.GRASS : Terrain.HIGH_GRASS, x, y);
		for (int y = 14; y <= 17; y++) for (int x = 11; x <= 14; x++) put(Terrain.WATER, x, y);
		for (int x = 2; x <= 5; x++) for (int y = 23; y <= 24; y++) put(Terrain.CHASM, x, y);
		for (int x = 12; x <= 14; x++) put(x == 13 ? Terrain.BOOKSHELF : Terrain.BARRICADE, x, 24);
		for (int x = 10; x <= 11; x++) put(Terrain.EMBERS, x, 24);

		// the traps
		put(Terrain.DOOR, 35, 9);
		room(36, 2, 42, 16);

		// a corridor of doors, with a dead end behind a secret one
		put(Terrain.DOOR, 25, 17);
		room(16, 18, 42, 18);
		room(16, 19, 42, 20);
		for (int x : new int[] {20, 24, 28, 32, 36}) {
			for (int y = 18; y <= 20; y++) put(Terrain.WALL, x, y);
			put(Terrain.DOOR, x, 19);
		}
		room(38, 22, 42, 24);
		put(Terrain.SECRET_DOOR, 40, 21);
		// one step wide, for whoever wants to block somebody's way
		put(Terrain.DOOR, 18, 21);
		for (int y = 22; y <= 24; y++) put(Terrain.EMPTY, 18, y);
		put(Terrain.DOOR, 18, 25);
		put(Terrain.DOOR, 8, 25);

		// the store
		Painter.fill(this, 2, 26, WIDTH - 4, HEIGHT - 28, Terrain.EMPTY_SP);

		// Seven rows of four with a free cell around each. The row of the door stays empty.
		for (int n = 0; n < TRAPS.size(); n++) trap(TRAPS.get(n), 36 + n % 4 * 2, 2 + n / 4 * 2);
		return true;
	}

	private void trap(Class<? extends Trap> kind, int x, int y) {
		Trap t = Reflection.newInstance(kind);
		put(Terrain.TRAP, x, y);
		setTrap(t.reveal(), at(x, y));
	}

	/** The cells of the store that hold an item, in reading order. Every third row is free to walk along. */
	static List<Integer> shelves() {
		List<Integer> out = new ArrayList<>();
		for (int y = 27; y <= HEIGHT - 3; y++) if ((y - 27) % 3 != 2) for (int x = 3; x <= WIDTH - 4; x++) if (x % 14 != 9) out.add(at(x, y));
		return out;
	}

	/** Where a plant of each kind grows. */
	static List<Integer> beds() {
		List<Integer> out = new ArrayList<>();
		for (int y = 19; y <= 22; y += 1) for (int x = 3 + (y - 19) % 2; x <= 13; x += 3) out.add(at(x, y));
		return out;
	}

	static boolean arena(int cell) {
		int x = cell % WIDTH, y = cell / WIDTH;
		return x >= 17 && x <= 33 && y >= 3 && y <= 15;
	}

	@Override public boolean activateTransition(Hero hero, LevelTransition way) { return way.type == LevelTransition.Type.REGULAR_EXIT && super.activateTransition(hero, way); }
	@Override public Mob createMob() { return null; }
	@Override protected void createMobs() {}
	@Override protected void createItems() {
		itemsToSpawn.clear();
		Arrays.fill(mapped, true);
	}
	@Override public Actor addRespawner() { return null; }
	@Override public int randomRespawnCell(Char ch) { return START; }
}
