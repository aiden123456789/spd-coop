package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import java.util.ArrayList;
import java.util.List;

/**
 * Holds the rooms and steps them in turn. One copy of the game runs every room, so the run-level
 * state - gold, energy, challenges, the generator - is shared between them, while each room's
 * floor and actors are swapped in and out around its own step. See
 * {@code docs/05-room-runtime.md} for the audit behind that split.
 *
 * <p>Nothing here touches a network; {@link GameServer} does, and drives this.
 */
public final class Server {

	private final List<Room> rooms = new ArrayList<>();
	private long seed;

	/**
	 * Starts a run. Every room this server opens shares the run-level state that {@code init}
	 * sets up, and {@code Actor.nextID} is left alone between them so that two rooms never hand
	 * out the same actor id.
	 */
	public void start(long seed) {
		this.seed = seed;
		Dungeon.seed = seed;
		Dungeon.init();
	}

	/** Forgets every floor and starts the next dungeon from the top. */
	void restart() {
		rooms.clear();
		start(seed + 1);
	}

	/** Goes on with floors read from a save. */
	void resume(List<Room> saved) {
		rooms.clear();
		rooms.addAll(saved);
		seed = Dungeon.seed;
	}

	/** Opens a floor for a fresh hero of the given class. */
	public Room open(int depth, int branch, HeroClass cls, Stands.Sink sink) {
		return open(depth, branch, Room.hero(cls), 1, sink);
	}

	/** Opens a floor for a hero who may have come from another one, in a run of {@code living} heroes. */
	public Room open(int depth, int branch, Hero hero, int living, Stands.Sink sink) {
		Room room = Room.create(depth, branch, hero, living, sink);
		rooms.add(room);
		return room;
	}

	/**
	 * Steps every open room once, in the order they were opened. A room that throws takes the
	 * whole step with it: a rule that broke is worth hearing about, and Part 3 can decide whether
	 * a room is dropped or the server stops.
	 */
	public void step() {
		int n = rooms.size();
		for (int i = 0; i < n; i++) rooms.get(i).step();
	}

	/** Stops stepping a room. Safe to call between steps, not from inside one. */
	public void close(Room room) {
		rooms.remove(room);
	}

	public List<Room> rooms() {
		return List.copyOf(rooms);
	}
}