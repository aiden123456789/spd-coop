package spdcoop.server.ws;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import spdcoop.net.WsFrame;
import spdcoop.net.WsFrame.Frame;
import spdcoop.net.WsHandshake;

/** Drives WsServer over a real loopback socket, with a hand-written HTTP client on the far side. */
@Timeout(20)
class WsTransportTest {
	private static byte[] b(String s) {
		return s.getBytes(StandardCharsets.US_ASCII);
	}

	/** One test fixture: a server on a free loopback port, a listener that records joins, and the raw clients. */
	private static final class Rig implements AutoCloseable {
		final WsServer server;
		final List<WsConnection> joined = new CopyOnWriteArrayList<>();
		Rig() throws IOException {
			server = new WsServer(0);
			server.start(joined::add);
		}
		int port() {
			return server.port();
		}
		@Override
		public void close() {
			server.close();
		}
	}

	/** A reply head plus the socket it came on; connect() has already consumed the head from the wire. */
	private record Reply(Socket socket, String head) {
	}

	/** Connects, sends a request head, reads the reply head and returns both halves of it. */
	private static Reply connect(int port, String head) throws IOException {
		Socket s = new Socket();
		s.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 5000);
		s.setSoTimeout(5000);
		OutputStream out = s.getOutputStream();
		out.write(b(head));
		out.flush();
		return new Reply(s, readHead(s));
	}

	/** Reads bytes until the blank line that ends an HTTP head; null when the peer hung up first. */
	private static String readHead(Socket s) throws IOException {
		InputStream in = s.getInputStream();
		ByteArrayOutputStream buf = new ByteArrayOutputStream();
		int tail = 0;
		while (true) {
			int c = in.read();
			if (c < 0) {
				return null;
			}
			buf.write(c);
			tail = c == '\n' ? tail + 1 : c == '\r' ? tail : 0;
			if (tail >= 2) {
				byte[] all = buf.toByteArray();
				return new String(all, 0, all.length - tail, StandardCharsets.US_ASCII);
			}
		}
	}

	private static String upgradeHead(int port) {
		return "GET /_spd HTTP/1.1\r\n"
				+ "Host: 127.0.0.1:" + port + "\r\n"
				+ "Upgrade: websocket\r\n"
				+ "Connection: Upgrade\r\n"
				+ "Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==\r\n"
				+ "Sec-WebSocket-Version: 13\r\n"
				+ "\r\n";
	}

	private static void await(String what, BooleanSupplier cond) throws InterruptedException {
		long deadline = System.currentTimeMillis() + 5000;
		while (!cond.getAsBoolean() && System.currentTimeMillis() < deadline) {
			Thread.sleep(10);
		}
		if (!cond.getAsBoolean()) {
			fail("timed out waiting for " + what);
		}
	}

	private static List<byte[]> awaitMessages(WsConnection c, int want) throws InterruptedException {
		List<byte[]> out = new ArrayList<>();
		await(want + " message(s)", () -> {
			c.drain(out);
			return out.size() >= want;
		});
		return out;
	}

	/** Reads one unmasked frame the server sent, polling until it arrives. */
	private static Frame readFrame(Socket s) throws Exception {
		WsFrame.Parser p = new WsFrame.Parser(false); // the server's frames are unmasked
		byte[] buf = new byte[8192];
		long deadline = System.currentTimeMillis() + 5000;
		while (System.currentTimeMillis() < deadline) {
			s.setSoTimeout(200);
			int n;
			try {
				n = s.getInputStream().read(buf);
			} catch (SocketTimeoutException e) {
				continue;
			}
			if (n < 0) {
				break;
			}
			List<Frame> got = p.feed(buf, 0, n);
			if (!got.isEmpty()) {
				return got.get(0);
			}
		}
		fail("the server sent no frame");
		return null;
	}

	@Test
	void upgradeHandshakeAnswersWith101() throws Exception {
		try (Rig rig = new Rig()) {
			Reply r = connect(rig.port(), upgradeHead(rig.port()));
			await("the join", () -> rig.joined.size() == 1);
			WsConnection conn = rig.joined.get(0);
			assertFalse(conn.closed());
			assertTrue(conn.remote().contains("127.0.0.1"), conn.remote());
			r.socket().close();
			await("the connection dropped", conn::closed);
		}
	}

	@Test
	void messagesFlowBothWays() throws Exception {
		try (Rig rig = new Rig()) {
			Reply r = connect(rig.port(), upgradeHead(rig.port()));
			await("the join", () -> rig.joined.size() == 1);
			WsConnection conn = rig.joined.get(0);
			byte[] frame = WsFrame.encode(WsFrame.OP_TEXT, b("hello"), true); // clients mask
			OutputStream out = r.socket().getOutputStream();
			out.write(frame);
			out.flush();
			assertArrayEquals(b("hello"), awaitMessages(conn, 1).get(0));
			conn.send("hello back");
			Frame f = readFrame(r.socket());
			assertEquals(WsFrame.OP_TEXT, f.opcode());
			assertArrayEquals(b("hello back"), f.payload());
			r.socket().close();
		}
	}

	@Test
	void severalClientsAreAcceptedOnOneThread() throws Exception {
		try (Rig rig = new Rig()) {
			Reply a = connect(rig.port(), upgradeHead(rig.port()));
			await("the first", () -> rig.joined.size() == 1); // or they can join in the other order
			Reply c = connect(rig.port(), upgradeHead(rig.port()));
			await("two joins", () -> rig.joined.size() == 2);
			assertEquals(2, rig.server.connections().size());
			byte[] fromA = WsFrame.encode(WsFrame.OP_TEXT, b("to server a"), true);
			byte[] fromC = WsFrame.encode(WsFrame.OP_TEXT, b("to server c"), true);
			a.socket().getOutputStream().write(fromA);
			a.socket().getOutputStream().flush();
			c.socket().getOutputStream().write(fromC);
			c.socket().getOutputStream().flush();
			assertArrayEquals(b("to server a"), awaitMessages(rig.joined.get(0), 1).get(0));
			assertArrayEquals(b("to server c"), awaitMessages(rig.joined.get(1), 1).get(0));
			a.socket().close();
			c.socket().close();
		}
	}

	@Test
	void aPlainGetIsRefusedWith426() throws Exception {
		try (Rig rig = new Rig()) {
			Reply r = connect(rig.port(), "GET /_spd HTTP/1.1\r\nHost: x\r\n\r\n");
			assertNotNull(r.head());
			assertTrue(r.head().startsWith("HTTP/1.1 426"), r.head());
			assertEquals(0, rig.joined.size());
			r.socket().close();
		}
	}

	@Test
	void aBrokenRequestLineIsRefusedWith400() throws Exception {
		try (Rig rig = new Rig()) {
			Reply r = connect(rig.port(), "not a request\r\n\r\n");
			assertNotNull(r.head());
			assertTrue(r.head().startsWith("HTTP/1.1 400"), r.head());
			assertEquals(0, rig.joined.size());
			r.socket().close();
		}
	}

	@Test
	void aHandshakeWithoutAKeyIsRefused() throws Exception {
		try (Rig rig = new Rig()) {
			Reply r = connect(rig.port(), "GET /_spd HTTP/1.1\r\n"
					+ "Host: x\r\n"
					+ "Upgrade: websocket\r\n"
					+ "Connection: Upgrade\r\n"
					+ "Sec-WebSocket-Version: 13\r\n"
					+ "\r\n");
			assertNotNull(r.head());
			assertTrue(r.head().startsWith("HTTP/1.1 426"), r.head());
			assertEquals(0, rig.joined.size());
			r.socket().close();
		}
	}

	@Test
	void aClientThatHangsUpMidHeadIsDroppedQuietly() throws Exception {
		try (Rig rig = new Rig()) {
			Socket s = new Socket();
			s.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), rig.port()), 5000);
			s.getOutputStream().write(b("GET /_spd HTTP/1.1\r\nHo"));
			s.getOutputStream().flush();
			s.close(); // no blank line, no reply worth reading
			assertEquals(0, rig.joined.size());
			// the accept thread must still work afterwards
			Reply good = connect(rig.port(), upgradeHead(rig.port()));
			await("the join after a bad head", () -> rig.joined.size() == 1);
			good.socket().close();
		}
	}

	@Test
	void closeShutsThePortAndDropsLiveConnections() throws Exception {
		Rig rig = new Rig();
		Reply r = connect(rig.port(), upgradeHead(rig.port()));
		await("the join", () -> rig.joined.size() == 1);
		WsConnection conn = rig.joined.get(0);
		rig.close();
		await("the connection closed", conn::closed);
		assertTrue(rig.server.connections().isEmpty());
		rig.close(); // idempotent
	}

	@Test
	void startTwiceIsRefused() throws Exception {
		try (Rig rig = new Rig()) {
			assertThrows(IllegalStateException.class, () -> rig.server.start(rig.joined::add));
			assertThrows(IllegalArgumentException.class, () -> rig.server.start(null));
		}
	}

	@Test
	void theAcceptHeaderCarriesTheRfcVector() throws Exception {
		try (Rig rig = new Rig()) {
			// connect() has already read the head into a String and thrown it away, so redo it by hand
			Socket s = new Socket();
			s.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), rig.port()), 5000);
			s.setSoTimeout(5000);
			OutputStream out = s.getOutputStream();
			out.write(b(upgradeHead(rig.port())));
			out.flush();
			String head = readHead(s);
			assertNotNull(head);
			assertTrue(head.startsWith("HTTP/1.1 101"), head);
			assertTrue(head.contains("Sec-WebSocket-Accept: " + WsHandshake.accept("dGhlIHNhbXBsZSBub25jZQ==")), head);
			s.close();
		}
	}
}