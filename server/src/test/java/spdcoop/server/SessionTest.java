package spdcoop.server;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import spdcoop.net.Codec;
import spdcoop.net.Message;
import spdcoop.net.Messages;
import spdcoop.net.WsFrame;
import spdcoop.server.ws.WsConnection;

/** Rules 1-9 of Session, driven over a real loopback socket pair. */
@Timeout(10)
class SessionTest {
	private static long deadline() {
		return System.currentTimeMillis() + 5000;
	}

	private static Message move(int i) {
		return new Messages.Move(i, i);
	}

	private static void sleep(long ms) {
		try {
			Thread.sleep(ms);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private static boolean await(BooleanSupplier cond, long end) {
		while (!cond.getAsBoolean() && System.currentTimeMillis() < end) {
			sleep(20);
		}
		return cond.getAsBoolean();
	}

	/** Reads whole frames off the raw client; the server's frames are unmasked, so peerMasks is false. */
	private static List<WsFrame.Frame> pump(Socket sock, WsFrame.Parser p, int want, long end) throws IOException {
		List<WsFrame.Frame> out = new ArrayList<>();
		InputStream in = sock.getInputStream();
		byte[] buf = new byte[4096];
		while (out.size() < want && System.currentTimeMillis() < end) {
			int n = in.available() > 0 ? in.read(buf) : -1;
			if (n > 0) {
				out.addAll(p.feed(buf, 0, n)); // the parser copies what it is given
			} else {
				sleep(20);
			}
		}
		return out;
	}

	private static List<Message> takeUntil(Session s, int want, long end) {
		List<Message> all = new ArrayList<>();
		while (all.size() < want && System.currentTimeMillis() < end) {
			all.addAll(s.take());
			if (all.size() < want) {
				sleep(20);
			}
		}
		return all;
	}

	@Test
	void rule1ConstructorValidatesAndLeavesTheSocketAlone() throws Exception {
		try (Pair pair = new Pair()) {
			assertThrows(IllegalArgumentException.class, () -> new Session(1, "ann", null));
			assertThrows(IllegalArgumentException.class, () -> new Session(1, null, pair.conn));
			assertThrows(IllegalArgumentException.class, () -> new Session(-1, "ann", pair.conn));
			Session s = new Session(0, "ann", pair.conn);
			assertFalse(s.conn().closed());
			pair.client.setSoTimeout(200);
			try {
				assertEquals(-1, pair.client.getInputStream().read());
				fail("the constructor wrote to the socket");
			} catch (SocketTimeoutException quiet) {
				// nothing arrived: the session is inert
			}
		}
	}

	@Test
	void rule2And3GettersReturnWhatWasGiven() throws Exception {
		try (Pair pair = new Pair()) {
			Session s = new Session(42, "zed", pair.conn);
			assertEquals(42, s.id());
			assertEquals("zed", s.name());
			assertSame(pair.conn, s.conn());
		}
	}

	@Test
	void rule4And5SendWritesOneBinaryFramePerMessage() throws Exception {
		try (Pair pair = new Pair()) {
			Session s = new Session(1, "ann", pair.conn);
			assertThrows(NullPointerException.class, () -> s.send(null));
			s.send(move(1));
			WsFrame.Parser p = new WsFrame.Parser(false);
			List<WsFrame.Frame> one = pump(pair.client, p, 1, deadline());
			assertEquals(1, one.size());
			assertEquals(WsFrame.OP_BINARY, one.get(0).opcode());
			assertEquals(move(1), Codec.decode(one.get(0).payload()));
			s.send(move(2));
			s.send(move(3));
			List<WsFrame.Frame> two = pump(pair.client, p, 2, deadline());
			assertEquals(2, two.size());
			assertEquals(move(2), Codec.decode(two.get(0).payload()));
			assertEquals(move(3), Codec.decode(two.get(1).payload()));
			assertTrue(pump(pair.client, p, 1, System.currentTimeMillis() + 300).isEmpty());
		}
	}

	@Test
	void rule6TakeDecodesInArrivalOrderAndIsEmptyWhenIdle() throws Exception {
		try (Pair pair = new Pair()) {
			Session s = new Session(1, "ann", pair.conn);
			assertTrue(s.take().isEmpty());
			OutputStream out = pair.client.getOutputStream();
			out.write(WsFrame.encode(WsFrame.OP_BINARY, Codec.encode(move(1)), true));
			out.write(WsFrame.encode(WsFrame.OP_BINARY, Codec.encode(move(2)), true));
			out.flush();
			assertEquals(List.of(move(1), move(2)), takeUntil(s, 2, deadline()));
			assertTrue(s.take().isEmpty());
		}
	}

	@Test
	void rule7BadPayloadStopsTheScanButDoesNotClose() throws Exception {
		try (Pair pair = new Pair()) {
			Session s = new Session(1, "ann", pair.conn);
			OutputStream out = pair.client.getOutputStream();
			out.write(WsFrame.encode(WsFrame.OP_BINARY, Codec.encode(move(1)), true));
			out.write(WsFrame.encode(WsFrame.OP_BINARY, new byte[] {(byte) 0x7F}, true));
			out.write(WsFrame.encode(WsFrame.OP_BINARY, Codec.encode(move(2)), true));
			out.flush();
			List<Message> got = new ArrayList<>();
			long end = deadline();
			while (!s.lost() && System.currentTimeMillis() < end) {
				got.addAll(s.take());
				sleep(20);
			}
			got.addAll(s.take());
			assertEquals(List.of(move(1)), got);
			assertTrue(s.lost());
			assertFalse(s.conn().closed());
			assertTrue(s.take().isEmpty());
		}
	}

	@Test
	void rule8LostAfterFailedSendAndAfterPeerClose() throws Exception {
		try (Pair pair = new Pair()) {
			Session s = new Session(1, "ann", pair.conn);
			pair.client.close();
			IOException boom = null;
			long end = deadline();
			while (boom == null && System.currentTimeMillis() < end) {
				try {
					s.send(move(1));
				} catch (IOException e) {
					boom = e;
				}
				if (boom == null) {
					sleep(50);
				}
			}
			assertNotNull(boom);
			assertTrue(s.lost());
			assertTrue(s.take().isEmpty());
			s.close(1000, "bye");
		}
		try (Pair pair = new Pair()) {
			Session s = new Session(2, "bob", pair.conn);
			pair.client.close();
			assertTrue(await(s::lost, deadline()));
			assertTrue(s.take().isEmpty());
		}
	}

	@Test
	void rule9CloseIsIdempotentAndSetsLost() throws Exception {
		try (Pair pair = new Pair()) {
			Session s = new Session(1, "ann", pair.conn);
			s.close(1000, "bye");
			assertTrue(s.conn().closed());
			assertTrue(s.lost());
			s.close(1000, "bye");
			assertTrue(s.conn().closed());
			WsFrame.Parser p = new WsFrame.Parser(false);
			List<WsFrame.Frame> frames = pump(pair.client, p, 1, deadline());
			assertEquals(1, frames.size());
			assertEquals(1000, WsFrame.status(frames.get(0)));
			assertEquals("bye", WsFrame.reason(frames.get(0)));
		}
	}

	private static final class Pair implements AutoCloseable {
		final Socket client;
		final Socket server;
		final WsConnection conn;

		Pair() throws IOException {
			ServerSocket ss = new ServerSocket(0, 4, InetAddress.getLoopbackAddress());
			client = new Socket();
			client.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), ss.getLocalPort()), 5000);
			server = ss.accept();
			ss.close();
			conn = new WsConnection(server);
			conn.start();
		}

		public void close() throws IOException {
			conn.close(WsFrame.CLOSE_GOING_AWAY, "test over");
			client.close();
		}
	}
}
