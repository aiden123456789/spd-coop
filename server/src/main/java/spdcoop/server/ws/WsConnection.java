package spdcoop.server.ws;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;
import spdcoop.net.ProtocolException;
import spdcoop.net.WsFrame;
import spdcoop.net.WsFrame.Frame;
import spdcoop.net.WsHandshake;

/**
 * One socket, one reader thread, one inbox the host drains. This class holds no game state
 * and knows nothing about rooms: it moves bytes and nothing else.
 */
public final class WsConnection {
	private static final int MAX_INBOX = 4096;
	/** What a player sends is short. Only the host sends floors. */
	private static final int MAX_FROM_PLAYER = 8 * 1024;
	private static final AtomicInteger SEQ = new AtomicInteger();
	private final Socket socket;
	private final WsFrame.Parser parser;
	/** Whether this is the connecting end, whose frames RFC 6455 wants masked. */
	private final boolean client;
	private final ArrayBlockingQueue<byte[]> inbox = new ArrayBlockingQueue<>(MAX_INBOX);
	private final Object lock = new Object();
	private final int id = SEQ.incrementAndGet();
	private final AtomicInteger dropped = new AtomicInteger();
	private volatile boolean closed;
	private volatile String closeReason = "";
	private volatile boolean started;
	private volatile Thread reader;

	/** The listening end of an upgraded socket. */
	public WsConnection(Socket socket) { this(socket, false); }

	private WsConnection(Socket socket, boolean client) {
		if (socket == null) throw new IllegalArgumentException("socket is null");
		this.socket = socket; // rule 1: no thread, no read until start()
		this.client = client;
		parser = new WsFrame.Parser(!client); // a server's peers must mask, a client's must not
		// Many small messages: waiting to fill a packet would make every step stutter.
		try { socket.setTcpNoDelay(true); } catch (IOException ignored) { }
	}

	/** Connects to a server and upgrades the socket. The returned connection is already reading. */
	public static WsConnection connect(String host, int port, int timeoutMs) throws IOException {
		Socket socket = new Socket();
		try {
			socket.connect(new InetSocketAddress(host, port), timeoutMs);
			socket.setSoTimeout(timeoutMs);
			byte[] raw = new byte[16];
			new SecureRandom().nextBytes(raw);
			String key = Base64.getEncoder().encodeToString(raw);
			socket.getOutputStream().write(WsHandshake.request(host, key));
			if (!WsHandshake.accepted(WsServer.readHead(socket), key)) throw new IOException("This is not a game server");
			socket.setSoTimeout(0);
			WsConnection c = new WsConnection(socket, true);
			c.start();
			return c;
		} catch (IOException | RuntimeException e) {
			try { socket.close(); } catch (IOException ignored) { }
			if (e instanceof IOException io) throw io;
			throw new IOException(e.getMessage(), e);
		}
	}

	/** Why the other end closed the connection, or "" when it did not say. */
	public String closeReason() { return closeReason; }

	public void start() {
		synchronized (lock) {
			if (started) throw new IllegalStateException("already started"); // rule 2
			started = true;
			Thread t = new Thread(this::run, "ws-reader-" + id);
			t.setDaemon(true);
			reader = t;
			t.start();
		}
	}

	public int drain(List<byte[]> into) {
		if (into == null) throw new IllegalArgumentException("into is null");
		int n = 0;
		byte[] m;
		while ((m = inbox.poll()) != null) { into.add(m); n++; } // rule 4: never waits
		return n;
	}

	/** The next message, or null when none has arrived. */
	public byte[] poll() { return inbox.poll(); }

	public void send(String text) throws IOException {
		if (text == null) throw new IOException("text is null");
		write(WsFrame.encode(WsFrame.OP_TEXT, text.getBytes(StandardCharsets.UTF_8), client));
	}

	public void send(byte[] payload) throws IOException {
		if (payload == null) throw new IOException("payload is null");
		write(WsFrame.encode(WsFrame.OP_BINARY, payload, client)); // rule 6: empty is legal
	}

	public void close(int code, String reason) {
		if (closed) return; // rule 8: idempotent
		closed = true; // (a)
		try {
			byte[] frame = WsFrame.close(code, reason);
			// Two header bytes, then the body: a control frame is never long enough for more.
			if (client) frame = WsFrame.encode(WsFrame.OP_CLOSE, Arrays.copyOfRange(frame, 2, frame.length), true);
			synchronized (lock) { // (b) best effort, under the write lock
				OutputStream out = socket.getOutputStream();
				out.write(frame);
				out.flush();
			}
		} catch (IOException ignored) { }
		try { socket.close(); } catch (IOException ignored) { } // (c)
		Thread t = reader;
		if (t != null && t != Thread.currentThread()) t.interrupt(); // (d)
	}

	public boolean closed() { return closed; }

	public int dropped() { return dropped.get(); }

	/** The other computer, without the port, which is a new one for every connection. */
	public String address() { return socket.getInetAddress() == null ? "" : socket.getInetAddress().getHostAddress(); }

	public String remote() {
		if (closed) return "closed";
		try {
			SocketAddress a = socket.getRemoteSocketAddress();
			return a == null ? "closed" : a.toString();
		} catch (RuntimeException e) { return "closed"; }
	}

	private void run() {
		byte[] buf = new byte[8192];
		try {
			InputStream in = socket.getInputStream();
			while (!closed) {
				int n = in.read(buf);
				if (n < 0) return; // rule 11: plain disconnect, send nothing back
				List<Frame> frames;
				try {
					frames = parser.feed(buf, 0, n);
				} catch (ProtocolException e) { // rule 10: a bad frame is fatal
					close(WsFrame.CLOSE_PROTOCOL, e.getMessage() == null ? "bad frame" : e.getMessage());
					return;
				}
				for (Frame f : frames) {
					if (!handle(f)) return;
				}
			}
		} catch (IOException e) {
			// rule 12: any other socket error ends the loop the same quiet way
		} catch (RuntimeException e) {
			// rule 12: the reader thread must always die, never throw
		} finally {
			closed = true; // rule 12: mark closed, interrupt nobody
		}
	}

	private boolean handle(Frame f) {
		switch (f.opcode()) {
			case WsFrame.OP_TEXT, WsFrame.OP_BINARY -> {
				if (!client && f.payload().length > MAX_FROM_PLAYER) {
					close(WsFrame.CLOSE_POLICY, "message too long");
					return false;
				}
				if (!inbox.offer(f.payload())) { // rule 9: never block on a busy host
					dropped.incrementAndGet(); // rule 15
					close(WsFrame.CLOSE_POLICY, "inbox full");
					return false;
				}
			}
			case WsFrame.OP_PING -> { // rule 3: answered here, not queued for the host
				try { write(WsFrame.encode(WsFrame.OP_PONG, f.payload(), client)); }
				catch (IOException e) { return false; }
			}
			case WsFrame.OP_PONG -> { } // rule 3: ignored
			case WsFrame.OP_CLOSE -> { // echo the code back, except 1005 which is reserved and may not go on the wire
				int code = WsFrame.status(f);
				closeReason = WsFrame.reason(f);
				close(code == 1005 ? WsFrame.CLOSE_NORMAL : code, WsFrame.reason(f));
				return false;
			}
			default -> { }
		}
		return true;
	}

	private void write(byte[] frame) throws IOException {
		synchronized (lock) {
			if (closed) throw new IOException("closed"); // rule 7
			try {
				OutputStream out = socket.getOutputStream();
				out.write(frame); // one call, then flush: no interleaved half frames
				out.flush();
			} catch (IOException e) {
				abort(); // rule 7: rule 8's cleanup, without a close frame
				throw e;
			}
		}
	}

	private void abort() {
		closed = true;
		try { socket.close(); } catch (IOException ignored) { }
		Thread t = reader;
		if (t != null && t != Thread.currentThread()) t.interrupt();
	}
}
