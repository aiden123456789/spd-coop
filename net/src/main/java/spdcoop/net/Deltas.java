package spdcoop.net;

/**
 * The payload bytes inside a {@link Messages.Delta.Change}. The codec carries a change's payload
 * as opaque bytes, so the host that builds one and the client that reads one need the same
 * varint writer and reader; this is where they get it, reusing {@code Codec}'s own {@code W} and
 * {@code R} so the encoding cannot drift between the two ends.
 *
 * <p>The layouts are the ones {@link Messages.Delta} documents: kind 1 is zigzag x then zigzag y,
 * kind 2 is zigzag hp. Kinds 3 and 4 are fixed-width and need no help here - kind 3 is one byte
 * and kind 4 is empty - and neither does kind 5, which is a save only the game can read.
 *
 * <p>{@code DeltasTest} proves the match by round-tripping a whole {@link Messages.Delta} through
 * {@link Codec#encode} and {@link Codec#decode} and reading the payload back out of the change
 * that survives, rather than by comparing against a second implementation of the same writer.
 */
public final class Deltas {
	private Deltas() {}

	/** A {@code KIND_MOVE} payload: zigzag x then zigzag y. */
	public static byte[] move(int x, int y) {
		Codec.W w = new Codec.W(12);
		w.zig(x);
		w.zig(y);
		return w.out();
	}

	/** A {@code KIND_HP} payload: zigzag hp. */
	public static byte[] hp(int v) {
		Codec.W w = new Codec.W(6);
		w.zig(v);
		return w.out();
	}

	/**
	 * Reads a {@code KIND_MOVE} payload back. A payload that is not exactly two varints - too few,
	 * or one with bytes left over - is a {@link ProtocolException}, because a change the client
	 * cannot read exactly is worse than one it never got.
	 */
	public static int[] readMove(byte[] payload) {
		Codec.R r = new Codec.R(payload == null ? new byte[0] : payload);
		int x = r.zig();
		int y = r.zig();
		if (!r.done()) throw new ProtocolException("move payload has trailing bytes");
		return new int[] {x, y};
	}

	/** Reads a {@code KIND_HP} payload back; a payload that is not exactly one varint is refused. */
	public static int readHp(byte[] payload) {
		Codec.R r = new Codec.R(payload == null ? new byte[0] : payload);
		int v = r.zig();
		if (!r.done()) throw new ProtocolException("hp payload has trailing bytes");
		return v;
	}
}