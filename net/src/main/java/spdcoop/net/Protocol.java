package spdcoop.net;

/** Protocol constants shared by both ends. The byte-level format lives in docs/04-protocol.md. */
public final class Protocol {
	/** Bumped when the format changes incompatibly. Hello and Welcome exchange it. */
	public static final int VERSION = 5;

	/** Longest player name and chat line the server accepts; the codec itself stays dumb. */
	public static final int NAME_MAX = 32;
	public static final int CHAT_MAX = 256;

	/** Longest secret in a Hello. Ours have 32 characters. */
	public static final int TOKEN_MAX = 64;

	private Protocol() {}
}