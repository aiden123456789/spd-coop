package spdcoop.server.ws;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import spdcoop.net.WsFrame;
import spdcoop.net.WsFrame.Frame;

@Timeout(10)
class WsConnectionTest {
	private static byte[] b(String s) { return s.getBytes(StandardCharsets.UTF_8); }

	private static final class Pair implements AutoCloseable {
		final Socket server;
		final Socket client;
		final WsConnection conn;
		Pair(Socket server, Socket client, WsConnection conn) {
			this.server = server; this.client = client; this.conn = conn;
		}
		@Override public void close() {
			conn.close(WsFrame.CLOSE_GOING_AWAY, "test over");
			try { client.close(); } catch (IOException ignored) { }
			try { server.close(); } catch (IOException ignored) { }
		}
	}

	private static Pair open() throws IOException {
		ServerSocket ss = new ServerSocket(0, 16, InetAddress.getLoopbackAddress());
		Socket client = new Socket();
		client.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), ss.getLocalPort()), 5000);
		Socket server = ss.accept();
		ss.close();
		return new Pair(server, client, new WsConnection(server));
	}

	private static void rawSend(Socket s, int opcode, boolean fin, byte[] payload) throws IOException {
		byte[] f = WsFrame.encode(opcode, payload, true); // clients must mask
		f[0] = (byte) ((fin ? 0x80 : 0x00) | (f[0] & 0x0F)); // encode() always sets fin
		s.getOutputStream().write(f);
		s.getOutputStream().flush();
	}

	private static void rawClose(Socket s, int code, String reason) throws IOException {
		byte[] text = reason == null ? new byte[0] : b(reason);
		byte[] body = new byte[2 + text.length];
		body[0] = (byte) (code >>> 8);
		body[1] = (byte) code;
		System.arraycopy(text, 0, body, 2, text.length);
		rawSend(s, WsFrame.OP_CLOSE, true, body); // a client's close must be masked like any other frame
	}

	private static List<Frame> readFrames(Socket s, int want) throws Exception {
		WsFrame.Parser p = new WsFrame.Parser(false); // the server's frames are unmasked
		byte[] buf = new byte[8192];
		List<Frame> out = new ArrayList<>();
		long deadline = System.currentTimeMillis() + 5000;
		while (out.size() < want && System.currentTimeMillis() < deadline) {
			s.setSoTimeout(200);
			int n;
			try { n = s.getInputStream().read(buf); } catch (SocketTimeoutException e) { continue; }
			if (n < 0) break;
			out.addAll(p.feed(buf, 0, n));
		}
		if (out.size() < want) fail("expected " + want + " frame(s) from the server, got " + out.size());
		return out;
	}

	private static void await(String what, BooleanSupplier cond) throws InterruptedException {
		long deadline = System.currentTimeMillis() + 5000;
		while (!cond.getAsBoolean() && System.currentTimeMillis() < deadline) Thread.sleep(10);
		if (!cond.getAsBoolean()) fail("timed out waiting for " + what);
	}

	private static List<byte[]> awaitMessages(WsConnection c, int want) throws InterruptedException {
		List<byte[]> out = new ArrayList<>();
		await(want + " message(s)", () -> { c.drain(out); return out.size() >= want; });
		return out;
	}

	@Test void nullSocketRefusedAndInertUntilStart() throws Exception {
		assertThrows(IllegalArgumentException.class, () -> new WsConnection(null)); // rule 1
		try (Pair p = open()) {
			rawSend(p.client, WsFrame.OP_TEXT, true, b("nobody home"));
			Thread.sleep(200);
			assertEquals(0, p.conn.drain(new ArrayList<>())); // rule 1: nothing read yet
			p.conn.start();
			assertThrows(IllegalStateException.class, p.conn::start); // rule 2
			assertEquals(1, awaitMessages(p.conn, 1).size());
		}
	}

	@Test void textAndBinaryArrive() throws Exception {
		try (Pair p = open()) {
			p.conn.start();
			rawSend(p.client, WsFrame.OP_TEXT, true, b("hello"));
			rawSend(p.client, WsFrame.OP_BINARY, true, new byte[] {1, 2, 3});
			List<byte[]> got = awaitMessages(p.conn, 2);
			assertArrayEquals(b("hello"), got.get(0));
			assertArrayEquals(new byte[] {1, 2, 3}, got.get(1));
		}
	}

	@Test void emptyBinaryRoundTrips() throws Exception {
		try (Pair p = open()) {
			p.conn.start();
			rawSend(p.client, WsFrame.OP_BINARY, true, new byte[0]);
			assertArrayEquals(new byte[0], awaitMessages(p.conn, 1).get(0));
			p.conn.send(new byte[0]); // rule 6: zero-length frame goes out
			Frame f = readFrames(p.client, 1).get(0);
			assertEquals(WsFrame.OP_BINARY, f.opcode());
			assertArrayEquals(new byte[0], f.payload());
		}
	}

	@Test void nullPayloadsRejectedButConnectionSurvives() throws Exception {
		try (Pair p = open()) {
			p.conn.start();
			assertThrows(IOException.class, () -> p.conn.send((String) null));
			assertThrows(IOException.class, () -> p.conn.send((byte[]) null));
			assertFalse(p.conn.closed());
			p.conn.send("still here"); // send() writes to the peer, so read it back off the raw client
			Frame f = readFrames(p.client, 1).get(0);
			assertEquals(WsFrame.OP_TEXT, f.opcode());
			assertArrayEquals(b("still here"), f.payload());
		}
	}

	@Test void drainOrderAndEmptyInbox() throws Exception {
		try (Pair p = open()) {
			p.conn.start();
			assertEquals(0, p.conn.drain(new ArrayList<>())); // rule 4
			rawSend(p.client, WsFrame.OP_TEXT, true, b("a"));
			rawSend(p.client, WsFrame.OP_TEXT, true, b("b"));
			List<byte[]> into = new ArrayList<>();
			await("two messages", () -> { p.conn.drain(into); return into.size() >= 2; });
			assertEquals(2, into.size());
			assertArrayEquals(b("a"), into.get(0));
			assertArrayEquals(b("b"), into.get(1));
		}
	}

	@Test void drainAppendsToExistingList() throws Exception {
		try (Pair p = open()) {
			p.conn.start();
			List<byte[]> into = new ArrayList<>(List.of(b("keep")));
			rawSend(p.client, WsFrame.OP_TEXT, true, b("x"));
			await("appended message", () -> { p.conn.drain(into); return into.size() >= 2; });
			assertEquals(2, into.size());
			assertArrayEquals(b("keep"), into.get(0));
			assertArrayEquals(b("x"), into.get(1));
		}
	}

	@Test void pingIsAnsweredFromTheReaderThread() throws Exception {
		try (Pair p = open()) {
			p.conn.start();
			rawSend(p.client, WsFrame.OP_PING, true, b("hi"));
			List<Frame> out = readFrames(p.client, 1);
			assertEquals(1, out.size());
			Frame f = out.get(0);
			assertEquals(WsFrame.OP_PONG, f.opcode());
			assertTrue(f.fin());
			assertArrayEquals(b("hi"), f.payload());
			assertEquals(0, p.conn.drain(new ArrayList<>())); // rule 3: never queued
		}
	}

	@Test void pongIsIgnored() throws Exception {
		try (Pair p = open()) {
			p.conn.start();
			rawSend(p.client, WsFrame.OP_PONG, true, b("hi"));
			Thread.sleep(200);
			assertEquals(0, p.conn.drain(new ArrayList<>()));
			assertFalse(p.conn.closed());
		}
	}

	@Test void fragmentedMessageIsReassembled() throws Exception {
		try (Pair p = open()) {
			p.conn.start();
			rawSend(p.client, WsFrame.OP_TEXT, false, b("Hel"));
			rawSend(p.client, WsFrame.OP_CONT, true, b("lo"));
			assertArrayEquals(b("Hello"), awaitMessages(p.conn, 1).get(0));
		}
	}

	@Test void badFrameClosesTheConnection() throws Exception {
		try (Pair p = open()) {
			p.conn.start();
			// two bytes: the parser waits for a full header before it judges the first one
			p.client.getOutputStream().write(new byte[] {(byte) 0xFF, (byte) 0xFF});
			p.client.getOutputStream().flush();
			await("closed after a bad frame", p.conn::closed); // rule 10
		}
	}

	@Test void peerTcpDropEndsTheLoop() throws Exception {
		try (Pair p = open()) {
			p.conn.start();
			p.client.close();
			await("closed after the peer dropped TCP", p.conn::closed); // rule 11
		}
	}

	@Test void peerCloseFrameClosesAndOwnCloseIsANoOp() throws Exception {
		try (Pair p = open()) {
			p.conn.start();
			rawClose(p.client, WsFrame.CLOSE_GOING_AWAY, "bye");
			await("closed after the peer close frame", p.conn::closed); // rule 8
			p.conn.close(WsFrame.CLOSE_NORMAL, null); // second call: harmless
			assertTrue(p.conn.closed());
		}
	}

	@Test void sendAfterCloseThrowsClosed() throws Exception {
		try (Pair p = open()) {
			p.conn.start();
			p.conn.close(WsFrame.CLOSE_NORMAL, "done");
			assertTrue(p.conn.closed());
			IOException e = assertThrows(IOException.class, () -> p.conn.send("x"));
			assertEquals("closed", e.getMessage()); // rule 7
			assertTrue(p.conn.closed());
		}
	}

	@Test void closeTwiceIsHarmless() throws Exception {
		try (Pair p = open()) {
			p.conn.start();
			p.conn.close(WsFrame.CLOSE_GOING_AWAY, "one");
			p.conn.close(WsFrame.CLOSE_GOING_AWAY, "two"); // rule 8 idempotence
			assertTrue(p.conn.closed());
		}
	}

	@Test void fullInboxClosesWithPolicyAndCounts() throws Exception {
		try (Pair p = open()) {
			p.conn.start();
			try {
				for (int i = 0; i < 5000; i++) rawSend(p.client, WsFrame.OP_TEXT, true, new byte[] {'x'});
			} catch (IOException ignored) { // the server stopped reading, so the writer dies
			}
			await("closed after the inbox filled", p.conn::closed); // rule 9
			assertTrue(p.conn.dropped() >= 1, "dropped() was " + p.conn.dropped()); // rule 15
		}
	}

	@Test void remoteAddress() throws Exception {
		try (Pair p = open()) {
			p.conn.start();
			String r = p.conn.remote();
			assertNotNull(r);
			assertFalse(r.isEmpty());
			assertTrue(r.contains("127.0.0.1"), r); // rule 14
			p.conn.close(WsFrame.CLOSE_NORMAL, null);
			assertEquals("closed", p.conn.remote());
		}
	}

	@Test void twoWayTraffic() throws Exception {
		try (Pair a = open(); Pair b = open()) {
			a.conn.start();
			b.conn.start();
			a.conn.send("to client a");
			b.conn.send(new byte[] {7});
			rawSend(a.client, WsFrame.OP_TEXT, true, b("to server a"));
			rawSend(b.client, WsFrame.OP_BINARY, true, new byte[] {8});
			// the server-side inbox holds what the client sent, not what the server sent
			assertArrayEquals(b("to server a"), awaitMessages(a.conn, 1).get(0));
			assertArrayEquals(new byte[] {8}, awaitMessages(b.conn, 1).get(0));
			Frame fa = readFrames(a.client, 1).get(0);
			Frame fb = readFrames(b.client, 1).get(0);
			assertEquals(WsFrame.OP_TEXT, fa.opcode());
			assertArrayEquals(b("to client a"), fa.payload());
			assertEquals(WsFrame.OP_BINARY, fb.opcode());
			assertArrayEquals(new byte[] {7}, fb.payload());
			a.conn.close(WsFrame.CLOSE_NORMAL, "bye");
			b.conn.close(WsFrame.CLOSE_NORMAL, "bye");
			assertTrue(a.conn.closed());
			assertTrue(b.conn.closed());
		}
	}
}
