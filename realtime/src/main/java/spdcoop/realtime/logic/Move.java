package spdcoop.realtime.logic;

/** What someone can do in a fight, and the words for it: for "You" and for anybody else. */
public enum Move {
	STEP("move", "moves"),
	HIT("hit", "hits"),
	/** An attack that was dodged. */
	MISS("attack", "attacks"),
	WAIT("wait", "waits"),
	DRINK("drink", "drinks"),
	READ("read", "reads"),
	EAT("eat", "eats"),
	THROW("throw", "throws"),
	ZAP("zap", "zaps"),
	EQUIP("equip", "equips"),
	UNEQUIP("take off", "takes off"),
	DROP("drop", "drops"),
	USE("use", "uses"),
	OPEN("open", "opens"),
	UNLOCK("unlock", "unlocks");

	private static final Move[] ALL = values();

	public final String you, other;

	Move(String you, String other) {
		this.you = you;
		this.other = other;
	}

	/** The one with this number, or null. The numbers go over the network. */
	public static Move of(int n) { return n < 0 || n >= ALL.length ? null : ALL[n]; }

	/** What an action of an item, by the name the game has for it, amounts to. */
	public static Move ofItem(String action) {
		for (Move m : new Move[] {DRINK, READ, EAT, THROW, ZAP, EQUIP, UNEQUIP, DROP}) if (m.name().equals(action)) return m;
		return USE;
	}
}
