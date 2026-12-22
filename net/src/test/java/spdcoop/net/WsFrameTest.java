package spdcoop.net;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Rules 1 to 22 of the WebSocket frame layer. */
final class WsFrameTest {
	private static final byte[] KEY = {0x37, (byte) 0xfa, 0x21, 0x3d};
	private static final byte[] VECTOR = {(byte) 0x81, (byte) 0x85, 0x37, (byte) 0xfa, 0x21, 0x3d,
		(byte) 0x7f, (byte) 0x9f, 0x4d, 0x51, 0x58};

	private static byte[] utf(String s) {
		return s.getBytes(StandardCharsets.UTF_8);
	}

	private static byte[] fill(int n) {
		byte[] b = new byte[n];
		for (int i = 0; i < n; i++) {
			b[i] = (byte) (i * 31 + 7);
		}
		return b;
	}

	private static List<WsFrame.Frame> feed(WsFrame.Parser p, byte[] d) {
		return p.feed(d, 0, d.length);
	}

	private static byte[] concat(byte[] a, byte[] b) {
		byte[] c = new byte[a.length + b.length];
		System.arraycopy(a, 0, c, 0, a.length);
		System.arraycopy(b, 0, c, a.length, b.length);
		return c;
	}

	private static byte[] frag(int first, byte[] payload) {
		byte[] f = new byte[2 + payload.length];
		f[0] = (byte) first;
		f[1] = (byte) payload.length;
		System.arraycopy(payload, 0, f, 2, payload.length);
		return f;
	}

	private static byte[] bigFrame(int first, int len, byte[] payload) {
		byte[] f = new byte[10 + payload.length];
		f[0] = (byte) first;
		f[1] = 127;
		long v = len;
		for (int i = 7; i >= 0; i--) {
			f[2 + i] = (byte) v;
			v >>>= 8;
		}
		System.arraycopy(payload, 0, f, 10, payload.length);
		return f;
	}

	/** Rules 1 to 3 and 8: every length form, masked and not, text and binary. */
	@Test
	void roundTripEveryLength() {
		int[] lens = {0, 1, 125, 126, 127, 65535, 65536};
		for (int op : new int[] {WsFrame.OP_TEXT, WsFrame.OP_BINARY}) {
			for (boolean mask : new boolean[] {false, true}) {
				for (int n : lens) {
					byte[] payload = fill(n);
					byte[] wire = WsFrame.encode(op, payload, mask, KEY);
					int ext = n < 126 ? 0 : n < 65536 ? 2 : 8;
					assertEquals(0x80 | op, wire[0] & 0xFF); // rule 1
					assertEquals((mask ? 0x80 : 0) | (ext == 0 ? n : ext == 2 ? 126 : 127), wire[1] & 0xFF);
					assertEquals(2 + ext + (mask ? 4 : 0) + n, wire.length);
					if (ext == 2) {
						assertEquals(n, ((wire[2] & 0xFF) << 8) | (wire[3] & 0xFF));
					}
					if (ext == 8) {
						long v = 0;
						for (int i = 2; i < 10; i++) {
							v = (v << 8) | (wire[i] & 0xFF);
						}
						assertEquals(n, v);
					}
					int head = 2 + ext;
					if (mask) { // rule 3
						assertArrayEquals(KEY, Arrays.copyOfRange(wire, head, head + 4));
						byte[] want = new byte[n];
						for (int i = 0; i < n; i++) {
							want[i] = (byte) (payload[i] ^ KEY[i & 3]);
						}
						assertArrayEquals(want, Arrays.copyOfRange(wire, head + 4, head + 4 + n));
					} else {
						assertArrayEquals(payload, Arrays.copyOfRange(wire, head, head + n));
					}
					List<WsFrame.Frame> out = feed(new WsFrame.Parser(false), wire);
					assertEquals(1, out.size());
					assertEquals(op, out.get(0).opcode());
					assertTrue(out.get(0).fin());
					assertArrayEquals(payload, out.get(0).payload());
				}
			}
		}
	}

	/** The RFC 6455 5.7 vector, byte for byte, in both directions. */
	@Test
	void rfc6455Vector() {
		byte[] wire = WsFrame.encode(WsFrame.OP_TEXT, utf("Hello"), true, KEY);
		assertArrayEquals(VECTOR, wire);
		List<WsFrame.Frame> out = feed(new WsFrame.Parser(), wire);
		assertEquals(1, out.size());
		assertEquals(WsFrame.OP_TEXT, out.get(0).opcode());
		assertTrue(out.get(0).fin());
		assertEquals("Hello", new String(out.get(0).payload(), StandardCharsets.UTF_8));
	}

	/** Rules 4 and 5: what encode refuses, and what it ignores. */
	@Test
	void encodeRejectsBadArgs() {
		assertThrows(ProtocolException.class, () -> WsFrame.encode(0x3, new byte[0], false));
		assertThrows(ProtocolException.class, () -> WsFrame.encode(WsFrame.OP_TEXT, null, false));
		assertThrows(ProtocolException.class, () -> WsFrame.encode(WsFrame.OP_TEXT, null, true, null));
		assertThrows(ProtocolException.class, () -> WsFrame.encode(WsFrame.OP_TEXT, null, true, new byte[3]));
		assertEquals(6, WsFrame.encode(WsFrame.OP_TEXT, null, true, KEY).length); // rule 5: null is empty
		assertEquals(3, WsFrame.encode(WsFrame.OP_TEXT, utf("x"), false, new byte[1]).length); // rule 4: ignored
	}

	/** Rule 6: the payload is copied in, the accessor hands back the stored array. */
	@Test
	void frameCopiesPayload() {
		byte[] src = {1, 2, 3};
		WsFrame.Frame f = new WsFrame.Frame(WsFrame.OP_TEXT, true, src);
		src[0] = 9;
		assertEquals(WsFrame.OP_TEXT, f.opcode());
		assertTrue(f.fin());
		assertArrayEquals(new byte[] {1, 2, 3}, f.payload());
		assertSame(f.payload(), f.payload());
	}

	/** Rule 8: a header and payload split over four feeds is still one message. */
	@Test
	void splitAcrossFeeds() {
		byte[] wire = WsFrame.encode(WsFrame.OP_BINARY, fill(300), true, KEY);
		WsFrame.Parser p = new WsFrame.Parser(false);
		assertTrue(feed(p, new byte[] {wire[0]}).isEmpty());
		assertTrue(feed(p, Arrays.copyOfRange(wire, 1, 6)).isEmpty());
		assertTrue(feed(p, Arrays.copyOfRange(wire, 6, 100)).isEmpty());
		List<WsFrame.Frame> out = feed(p, Arrays.copyOfRange(wire, 100, wire.length));
		assertEquals(1, out.size());
		assertEquals(WsFrame.OP_BINARY, out.get(0).opcode());
		assertArrayEquals(fill(300), out.get(0).payload());
	}

	/** Rules 8 and 10: two whole messages in one feed come back in arrival order. */
	@Test
	void twoMessagesInOneFeed() {
		byte[] both = concat(WsFrame.encode(WsFrame.OP_TEXT, utf("one"), false),
			WsFrame.encode(WsFrame.OP_BINARY, new byte[] {2, 3}, false));
		List<WsFrame.Frame> out = feed(new WsFrame.Parser(false), both);
		assertEquals(2, out.size());
		assertEquals("one", new String(out.get(0).payload(), StandardCharsets.UTF_8));
		assertEquals(WsFrame.OP_BINARY, out.get(1).opcode());
		assertArrayEquals(new byte[] {2, 3}, out.get(1).payload());
	}

	/** Rule 10: fragments join into one frame, a PING between them stays separate. */
	@Test
	void fragmentedWithPingBetween() {
		WsFrame.Parser p = new WsFrame.Parser(false);
		byte[] a = fill(10);
		byte[] b = fill(7);
		assertTrue(feed(p, frag(0x02, a)).isEmpty());
		List<WsFrame.Frame> ping = feed(p, WsFrame.encode(WsFrame.OP_PING, utf("hi"), false));
		assertEquals(1, ping.size());
		assertEquals(WsFrame.OP_PING, ping.get(0).opcode());
		assertEquals("hi", new String(ping.get(0).payload(), StandardCharsets.UTF_8));
		List<WsFrame.Frame> out = feed(p, frag(0x80, b));
		assertEquals(1, out.size());
		assertEquals(WsFrame.OP_BINARY, out.get(0).opcode());
		assertTrue(out.get(0).fin());
		byte[] want = new byte[17];
		System.arraycopy(a, 0, want, 0, a.length);
		System.arraycopy(b, 0, want, 10, b.length);
		assertArrayEquals(want, out.get(0).payload());
	}

	/** Rules 11 to 15: bad headers, bad lengths, bad masking, bad control frames. */
	@Test
	void rejectsBadFrames() {
		byte[] rsv = WsFrame.encode(WsFrame.OP_TEXT, utf("x"), false);
		rsv[0] |= 0x40; // rule 11
		byte[] badOp = WsFrame.encode(WsFrame.OP_TEXT, utf("x"), false);
		badOp[0] = (byte) 0x83; // rule 12
		byte[] topByte = new byte[10];
		topByte[0] = (byte) 0x82;
		topByte[1] = 127;
		topByte[2] = 0x01; // rule 13
		byte[] tooBig = bigFrame(0x82, WsFrame.MAX_FRAME + 1, new byte[0]); // rule 13
		byte[] unmasked = WsFrame.encode(WsFrame.OP_TEXT, utf("x"), false); // rule 14
		byte[] notFinal = WsFrame.encode(WsFrame.OP_PING, utf("x"), false);
		notFinal[0] &= 0x7F; // rule 15
		byte[] fatControl = concat(new byte[] {(byte) 0x89, 126, 0, 126}, fill(126)); // rule 15
		assertThrows(ProtocolException.class, () -> feed(new WsFrame.Parser(false), rsv));
		assertThrows(ProtocolException.class, () -> feed(new WsFrame.Parser(false), badOp));
		assertThrows(ProtocolException.class, () -> feed(new WsFrame.Parser(false), topByte));
		assertThrows(ProtocolException.class, () -> feed(new WsFrame.Parser(false), tooBig));
		assertThrows(ProtocolException.class, () -> feed(new WsFrame.Parser(), unmasked));
		assertThrows(ProtocolException.class, () -> feed(new WsFrame.Parser(false), notFinal));
		assertThrows(ProtocolException.class, () -> feed(new WsFrame.Parser(false), fatControl));
	}

	/** A whole fragmented message may arrive in one read, and must come out of that same read. */
	@Test
	void fragmentsInOneReadComeOutAtOnce() {
		byte[] a = frag(0x01, utf("Hel"));
		byte[] b = WsFrame.encode(WsFrame.OP_CONT, utf("lo"), false);
		byte[] both = java.util.Arrays.copyOf(a, a.length + b.length);
		System.arraycopy(b, 0, both, a.length, b.length);
		var out = feed(new WsFrame.Parser(false), both);
		assertEquals(1, out.size());
		assertEquals("Hello", new String(out.get(0).payload(), java.nio.charset.StandardCharsets.UTF_8));
	}

	/** Rules 16 and 17: stray continuation, and a data frame inside an open message. */
	@Test
	void rejectsBadFragmentation() {
		byte[] stray = WsFrame.encode(WsFrame.OP_CONT, utf("x"), false);
		assertThrows(ProtocolException.class, () -> feed(new WsFrame.Parser(false), stray));
		WsFrame.Parser p = new WsFrame.Parser(false);
		assertTrue(feed(p, frag(0x01, utf("ab"))).isEmpty());
		byte[] second = WsFrame.encode(WsFrame.OP_TEXT, utf("cd"), false);
		assertThrows(ProtocolException.class, () -> feed(p, second));
	}

	/** Rule 18: four MAX_FRAME fragments fit, one more byte does not. */
	@Test
	void rejectsHugeMessage() {
		WsFrame.Parser p = new WsFrame.Parser(false);
		byte[] chunk = fill(WsFrame.MAX_FRAME);
		assertTrue(feed(p, bigFrame(0x02, chunk.length, chunk)).isEmpty());
		for (int i = 0; i < 3; i++) {
			assertTrue(feed(p, bigFrame(0x00, chunk.length, chunk)).isEmpty());
		}
		assertThrows(ProtocolException.class, () -> feed(p, bigFrame(0x80, 1, new byte[] {1})));
	}

	/** Rules 19 and 22: a 1-byte close payload is rejected, 0 bytes means no code. */
	@Test
	void rejectsShortClose() {
		byte[] one = WsFrame.encode(WsFrame.OP_CLOSE, new byte[] {1}, false);
		assertThrows(ProtocolException.class, () -> feed(new WsFrame.Parser(false), one));
		WsFrame.Frame none = feed(new WsFrame.Parser(false),
			WsFrame.encode(WsFrame.OP_CLOSE, new byte[0], false)).get(0);
		assertEquals(WsFrame.CLOSE_NORMAL, WsFrame.status(none));
		assertEquals("", WsFrame.reason(none));
	}

	/** Rule 20: bad arguments to feed surface as ProtocolException, never anything else. */
	@Test
	void feedWrapsBadInput() {
		WsFrame.Parser p = new WsFrame.Parser(false);
		assertThrows(ProtocolException.class, () -> p.feed(null, 0, 0));
		assertThrows(ProtocolException.class, () -> p.feed(new byte[4], 2, 5));
		assertThrows(ProtocolException.class, () -> p.feed(new byte[4], -1, 1));
	}

	/** Rule 9: closed() flips only when a close frame comes back. */
	@Test
	void closedFlag() {
		WsFrame.Parser p = new WsFrame.Parser(false);
		assertFalse(p.closed());
		assertEquals(1, feed(p, WsFrame.encode(WsFrame.OP_TEXT, utf("hi"), false)).size());
		assertFalse(p.closed());
		assertEquals(1, feed(p, WsFrame.close(WsFrame.CLOSE_GOING_AWAY, "bye")).size());
		assertTrue(p.closed());
	}

	/** Rules 21 and 22: close, status and reason round trip. */
	@Test
	void closeRoundTrip() {
		byte[] wire = WsFrame.close(WsFrame.CLOSE_GOING_AWAY, "bye");
		assertEquals(0x88, wire[0] & 0xFF); // FIN plus opcode CLOSE (0x8)
		assertEquals(0x05, wire[1] & 0xFF);
		WsFrame.Frame f = feed(new WsFrame.Parser(false), wire).get(0);
		assertEquals(WsFrame.OP_CLOSE, f.opcode());
		assertEquals(WsFrame.CLOSE_GOING_AWAY, WsFrame.status(f));
		assertEquals("bye", WsFrame.reason(f));
		WsFrame.Frame bare = feed(new WsFrame.Parser(false), WsFrame.close(WsFrame.CLOSE_NORMAL, null)).get(0);
		assertEquals(WsFrame.CLOSE_NORMAL, WsFrame.status(bare));
		assertEquals("", WsFrame.reason(bare));
		WsFrame.Frame empty = feed(new WsFrame.Parser(false), WsFrame.close(WsFrame.CLOSE_PROTOCOL, "")).get(0);
		assertEquals(WsFrame.CLOSE_PROTOCOL, WsFrame.status(empty));
		assertEquals("", WsFrame.reason(empty));
		assertThrows(ProtocolException.class, () -> WsFrame.close(999, null));
		assertThrows(ProtocolException.class, () -> WsFrame.close(5000, null));
		assertThrows(ProtocolException.class, () -> WsFrame.status(new WsFrame.Frame(WsFrame.OP_TEXT, true, new byte[0])));
	}
}
