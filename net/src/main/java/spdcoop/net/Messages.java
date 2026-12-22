package spdcoop.net;

import spdcoop.api.AttackMode;
import java.util.List;

/**
 * Every message on the wire, as a record. Client-to-server types are 0x01 to 0x0A;
 * server-to-client types are 0x81 to 0x8B, so the high bit of the type byte says the
 * direction and one {@code decode} serves both ends. The byte-level layout of each payload
 * is in {@code docs/04-protocol.md}; the codec must match it exactly.
 *
 * <p>Records holding {@code byte[]} (snapshot blobs, delta payloads) use identity equals;
 * compare them with {@link java.util.Arrays#equals} after a round trip.
 */
public final class Messages {
	private Messages() {}

	// ---------------------------------------------------------------- client to server

	/**
	 * First message a joiner sends. {@code password} may be empty. {@code heroClass} is the name of
	 * the game's own hero class constant, "WARRIOR" for example; the server checks it.
	 */
	public record Hello(int proto, String gameVer, String name, String password, String heroClass) implements Message {
		public static final int TYPE = 0x01;
	}

	/** One walking step; each value is -1, 0 or 1. Mirrors {@code HeroControl.move}. */
	public record Move(int dx, int dy) implements Message {
		public static final int TYPE = 0x02;
	}

	/** Attack pressed or released; held means keep swinging where the mode allows. */
	public record Attack(boolean pressed) implements Message {
		public static final int TYPE = 0x03;
	}

	/** Picks an enemy by actor id; -1 clears the target. */
	public record Target(int actorId) implements Message {
		public static final int TYPE = 0x04;
	}

	/** The player's attack mode choice. */
	public record Mode(AttackMode mode) implements Message {
		public static final int TYPE = 0x05;
	}

	/** Use the item in inventory {@code slot} on cell (x, y). The server checks it all. */
	public record UseItem(int slot, int x, int y) implements Message {
		public static final int TYPE = 0x06;
	}

	/** The answer to a {@link Question}; -1 means none, cancelled or timed out. */
	public record Choose(int questionId, int choice) implements Message {
		public static final int TYPE = 0x07;
	}

	/** A chat line. */
	public record Chat(String text) implements Message {
		public static final int TYPE = 0x08;
	}

	/** Milliseconds since the epoch, for the round-trip time echo. */
	public record Ping(long clientTime) implements Message {
		public static final int TYPE = 0x09;
	}

	/**
	 * Act on the cell (x, y), as a click on it would: walk there, attack what stands on it, open
	 * it. The server decides which, so the client never has to.
	 */
	public record Act(int x, int y) implements Message {
		public static final int TYPE = 0x0A;
	}

	// ---------------------------------------------------------------- server to client

	/** Acceptance: the joiner's id, the protocol in use, and this player's actor id on the floor. */
	public record Welcome(int playerId, int proto, int heroId) implements Message {
		public static final int TYPE = 0x81;
	}

	/** Refusal with a reason the client can show. */
	public record Refuse(String reason) implements Message {
		public static final int TYPE = 0x82;
	}

	/**
	 * The whole floor at once: {@code floor} and {@code hero} are gzip-compressed saves in the
	 * game's own Bundle format, so only the server needs to parse them.
	 */
	public record Snapshot(int depth, long timeMs, byte[] floor, byte[] hero) implements Message {
		public static final int TYPE = 0x83;
	}

	/** State changes since the last message, one per changed entity. */
	public record Delta(List<Change> changes) implements Message {
		public static final int TYPE = 0x84;
		/** Moved to a cell: payload is zigzag x then zigzag y. */
		public static final int KIND_MOVE = 1;
		/** New hit points: payload is zigzag hp. */
		public static final int KIND_HP = 2;
		/** New status byte: payload is one u8. */
		public static final int KIND_STATE = 3;
		/** Status bit on a hero: an enemy is in their line of sight or after them. */
		public static final int STATE_FIGHTING = 1;
		/** Gone from the floor: payload is empty. */
		public static final int KIND_REMOVE = 4;
		/**
		 * Arrived on the floor: payload is the actor itself, a gzip-compressed save in the game's
		 * Bundle format. Covers a creature spawned mid-fight and every hero but the receiver's own.
		 */
		public static final int KIND_ADD = 5;
		/**
		 * On a hero: the enemy they face began a turn. Payload is two u8, how long it lasts and how much of
		 * that is left, in steps of 20 ms. Two zeros mean that no enemy is awake.
		 */
		public static final int KIND_FOE_TURN = 6;

		public record Change(int entityId, int kind, byte[] payload) {}
	}

	/** One visible effect: a swing, hit, bolt, sound or text line. */
	public record Event(GameEvent event) implements Message {
		public static final int TYPE = 0x85;
	}

	/** A question the rules need an answer to, such as which target to hit. */
	public record Question(int questionId, String prompt, List<String> choices, long timeoutMs) implements Message {
		public static final int TYPE = 0x86;
	}

	/** How a {@link Question} was answered, broadcast so everyone sees the same outcome. */
	public record Result(int questionId, int choice) implements Message {
		public static final int TYPE = 0x87;
	}

	/** Who is in the party right now. */
	public record Party(List<Member> members) implements Message {
		public static final int TYPE = 0x88;

		public record Member(int playerId, String name, int hp, int hpMax, int depth, boolean alive) {}
	}

	/** Respawn countdown in milliseconds; 0 means the timer is off. */
	public record Respawn(long timerMs) implements Message {
		public static final int TYPE = 0x89;
	}

	/** Server time and the echoed {@link Ping#clientTime()}, for latency. */
	public record Pong(long serverTime, long echo) implements Message {
		public static final int TYPE = 0x8A;
	}

	/** A chat line from one player. */
	public record ChatMessage(int playerId, String name, String text) implements Message {
		public static final int TYPE = 0x8B;
	}

	// ---------------------------------------------------------------- event payloads

	/** The payload of an {@link Event}; each record names its own subtype byte. */
	public sealed interface GameEvent {
		int subtype();
	}

	/** A weapon swing at a cell, for the animation and sound. */
	public record Swing(int actorId, int x, int y) implements GameEvent {
		public static final int SUBTYPE = 1;
		@Override public int subtype() { return SUBTYPE; }
	}

	/** Damage landed: who was hit, by what, and how much. */
	public record Hit(int targetId, int sourceId, int dmg) implements GameEvent {
		public static final int SUBTYPE = 2;
		@Override public int subtype() { return SUBTYPE; }
	}

	/** A ranged effect travelling between two cells. */
	public record Bolt(int fromX, int fromY, int toX, int toY) implements GameEvent {
		public static final int SUBTYPE = 3;
		@Override public int subtype() { return SUBTYPE; }
	}

	/** A named game sound, played at the listener. */
	public record Sound(String name) implements GameEvent {
		public static final int SUBTYPE = 4;
		@Override public int subtype() { return SUBTYPE; }
	}

	/** A line of game text, such as the combat log. */
	public record Text(String text) implements GameEvent {
		public static final int SUBTYPE = 5;
		@Override public int subtype() { return SUBTYPE; }
	}
}