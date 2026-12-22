package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import java.util.ArrayList;
import java.util.List;

/**
 * Puts players on floors. A {@link Slot} is one room and the sessions in it; {@link #join} drops
 * a player into a slot that has space, or opens a new floor when none does. {@link #drop}
 * removes a player and closes their floor once nobody is left on it.
 *
 * <p>Everything here runs on the host thread and only there. Reader threads enqueue; they never
 * join or leave, because a room's globals are swapped in and out around the step and a second
 * thread putting a hero on a floor mid-step would corrupt them.
 *
 * <p>A player who leaves takes their hero along, so that enemies do not keep fighting a hero
 * nobody plays. Keeping the hero for a rejoin is phase 5 work, with saves.
 */
public final class Lobby {

	/** Players one floor holds before a second is opened. */
	public static final int MAX_PLAYERS = 5;
	/** The depth a new floor is opened at. Every floor part 3 opens is the first one. */
	public static final int START_DEPTH = 1;

	private final Server server;
	private final Stands.Sink sink;
	private final List<Slot> slots = new ArrayList<>();
	private int nextId = 1;

	/**
	 * One floor and the players on it. The hero list runs parallel to the player list, so
	 * {@link #heroOf} can answer which actor on the floor belongs to which player - the number
	 * {@code Welcome} reports and every later delta refers to.
	 */
	public static final class Slot {
		private final Room room;
		private final List<Session> players = new ArrayList<>();
		private final List<Hero> heroes = new ArrayList<>();

		Slot(Room room) { this.room = room; }

		public Room room() { return room; }
		public List<Session> players() { return List.copyOf(players); }
		public List<Hero> heroes() { return List.copyOf(heroes); }
		public int size() { return players.size(); }
		public boolean full() { return players.size() >= MAX_PLAYERS; }

		/** The hero on this floor belonging to {@code s}, or null when they are not on it. */
		public Hero heroOf(Session s) {
			int i = players.indexOf(s);
			return i < 0 ? null : heroes.get(i);
		}
	}

	public Lobby(Server server, Stands.Sink sink) {
		if (server == null) throw new IllegalArgumentException("server");
		if (sink == null) throw new IllegalArgumentException("sink");
		this.server = server;
		this.sink = sink;
	}

	/** The id the next player to join gets. Ids are never reused, so a stale delta cannot match. */
	public int nextId() { return nextId++; }

	/**
	 * Gives {@code s} a floor and returns the slot it landed in. The first player into a new slot
	 * is the hero {@link Server#open} already put on the floor; everyone after that arrives by
	 * {@link Room#addHero}, beside the first.
	 */
	public Slot join(Session s, HeroClass cls) {
		if (s == null) throw new IllegalArgumentException("session");
		if (cls == null) throw new IllegalArgumentException("hero class");
		Slot slot = null;
		for (Slot each : slots) {
			if (!each.full()) { slot = each; break; }
		}
		if (slot == null) {
			Room room = server.open(START_DEPTH, 0, cls, sink);
			slot = new Slot(room);
			slot.heroes.add(room.hero());
			slots.add(slot);
		} else {
			slot.heroes.add(slot.room.addHero(cls));
		}
		slot.players.add(s);
		return slot;
	}

	/**
	 * Removes a player and, when that empties their floor, closes it. A player who is not in the
	 * lobby is ignored rather than an error: dropping happens from several places and racing to
	 * drop the same session twice is normal.
	 */
	public void drop(Session s) {
		Slot found = null;
		for (Slot slot : slots) {
			int i = slot.players.indexOf(s);
			if (i < 0) continue;
			found = slot;
			slot.players.remove(i);
			Hero gone = slot.heroes.remove(i);
			if (!slot.players.isEmpty()) slot.room.removeHero(gone);
			break;
		}
		if (found != null && found.players.isEmpty()) {
			slots.remove(found);
			server.close(found.room);
		}
	}

	/** The slot a player is on, or null when they are not in the lobby. */
	public Slot slotOf(Session s) {
		for (Slot slot : slots) {
			if (slot.players.contains(s)) return slot;
		}
		return null;
	}

	/** Every open floor with its players, in the order they were opened. */
	public List<Slot> slots() { return List.copyOf(slots); }

	/** Every player in the lobby, in the order they joined. */
	public List<Session> players() {
		List<Session> all = new ArrayList<>();
		for (Slot slot : slots) all.addAll(slot.players);
		return all;
	}

	/** Every open floor, in the order they were opened. */
	public List<Room> rooms() {
		List<Room> all = new ArrayList<>();
		for (Slot slot : slots) all.add(slot.room);
		return all;
	}

	/** How many floors are open. */
	public int roomCount() { return slots.size(); }

	/** How many players are in the lobby. */
	public int playerCount() { return players().size(); }
}