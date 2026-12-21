package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import java.util.ArrayList;
import java.util.List;

/**
 * Holds the rooms and steps them in turn. One copy of the game runs every room, so the run-level
 * state - gold, energy, challenges, the generator - is shared between them, while each room's
 * floor and actors are swapped in and out around its own step. See
 * {@code docs/05-room-runtime.md} for the audit behind that split.
 *
 * <p>Nothing here touches a network yet. Part 3 gives it a transport, an in-game host and the
 * players that drive it; until then it is stepped by a test.
 */
public final class Server {

	/** How often the clock ticks, matching the real-time step the window runs. */
	public static final float DT = 1 / 40f;

	private final List<Room> rooms = new ArrayList<>();

	/**
	 * Starts a run. Every room this server opens shares the run-level state that {@code init}
	 * sets up, and {@code Actor.nextID} is left alone between them so that two rooms never hand
	 * out the same actor id.
	 */
	public void start(long seed) {
		Dungeon.seed = seed;
		Dungeon.init();
	}

	/** Opens a floor for a fresh hero of the given class. */
	public Room open(int depth, int branch, HeroClass cls, Stands.Sink sink) {
		Room room = Room.create(depth, branch, Room.hero(cls), sink);
		rooms.add(room);
		return room;
	}

	/**
	 * Steps every open room once, in the order they were opened. A room that throws takes the
	 * whole step with it: a rule that broke is worth hearing about, and Part 3 can decide whether
	 * a room is dropped or the server stops.
	 */
	public void step(float dt) {
		int n = rooms.size();
		for (int i = 0; i < n; i++) rooms.get(i).step(dt);
	}

	/** Stops stepping a room. Safe to call between steps, not from inside one. */
	public void close(Room room) {
		rooms.remove(room);
	}

	public List<Room> rooms() {
		return List.copyOf(rooms);
	}
}