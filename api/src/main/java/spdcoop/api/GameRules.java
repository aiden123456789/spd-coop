package spdcoop.api;

/**
 * Who decides the rules of the game on the screen. The multiplayer mod installs one while it shows a
 * network game; without it the player is alone and decides everything.
 */
public interface GameRules {
	enum Role {
		/** Playing alone, or not playing at all. */
		ALONE,
		/** The server belongs to this window. */
		HOSTING,
		/** Someone else's game. */
		JOINED
	}

	GameRules ALONE = new GameRules() {
		@Override public Role role() { return Role.ALONE; }
		@Override public void difficulty(Difficulty d) {}
	};

	Role role();

	/** Tells the server that the host has picked another difficulty. Only for {@link Role#HOSTING}. */
	void difficulty(Difficulty d);

	static GameRules get() { return Holder.current; }

	/** Null for playing alone again. */
	static void set(GameRules rules) { Holder.current = rules == null ? ALONE : rules; }

	final class Holder {
		private static volatile GameRules current = ALONE;

		private Holder() {}
	}
}
