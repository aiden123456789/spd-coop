package spdcoop.server.ws;

import spdcoop.net.ProtocolException;
import spdcoop.net.WsFrame;
import spdcoop.net.WsHandshake;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Semaphore;

/**
 * The listening half of the transport: upgrades HTTP requests to WebSocket
 * and hands each finished socket to a listener as a {@link WsConnection}. This class owns
 * ports and sockets only - no rooms, no sessions, no messages.
 */
public final class WsServer {
	/** Most bytes of request head we will read before dropping the peer. */
	public static final int MAX_HEAD = 16 * 1024;
	/** Idle time allowed mid-handshake before the peer is dropped. */
	public static final int HANDSHAKE_TIMEOUT_MS = 10_000;
	/** Peers that may be in the middle of the handshake at once. */
	private static final int MAX_SHAKING = 32;
	/** Called once per upgraded socket, on a thread of its own. */
	public interface Listener {
		void joined(WsConnection conn);
	}
	private final ServerSocket server;
	private final List<WsConnection> live = new ArrayList<>();
	private final Semaphore shaking = new Semaphore(MAX_SHAKING);
	private Thread acceptor;
	private Listener listener;
	private volatile boolean running;
	/** Binds the loopback interface only, so a stray server is never reachable from outside. */
	public WsServer(int port) throws IOException {
		this(port, InetAddress.getLoopbackAddress());
	}
	/** Binds one address; pass null to listen on every interface. */
	public WsServer(int port, InetAddress address) throws IOException {
		server = new ServerSocket();
		server.bind(new InetSocketAddress(address, port));
	}
	/** The port actually bound, which differs from the requested one when 0 was asked for. */
	public int port() {
		return server.getLocalPort();
	}
	/** Starts the accept thread. Calling it twice is a programming error. */
	public void start(Listener listener) {
		if (listener == null) {
			throw new IllegalArgumentException("null listener");
		}
		if (this.listener != null) {
			throw new IllegalStateException("already started");
		}
		this.listener = listener;
		running = true;
		acceptor = new Thread(this::acceptLoop, "ws-accept");
		acceptor.setDaemon(true);
		acceptor.start();
	}
	/** A snapshot of the connections still open; closed ones are dropped on the way out. */
	public List<WsConnection> connections() {
		synchronized (live) {
			live.removeIf(WsConnection::closed);
			return List.copyOf(live);
		}
	}
	/** Shuts the port, closes every live connection and stops the accept thread. Idempotent. */
	public void close() {
		running = false;
		List<WsConnection> doomed;
		synchronized (live) {
			doomed = new ArrayList<>(live);
			live.clear();
		}
		for (WsConnection conn : doomed) {
			conn.close(WsFrame.CLOSE_GOING_AWAY, "The host closed the game");
		}
		try {
			server.close();
		} catch (IOException ignored) {
			// already closed, or the port went away on its own
		}
		Thread thread = acceptor;
		if (thread != null) {
			thread.interrupt();
		}
	}
	private void acceptLoop() {
		while (running) {
			Socket socket;
			try {
				socket = server.accept();
			} catch (IOException e) {
				return; // close() pulled the plug, or the listening socket died underneath us
			}
			// Each on its own, so that one who connects and says nothing keeps nobody waiting.
			if (!shaking.tryAcquire()) {
				closeQuietly(socket);
				continue;
			}
			Thread t = new Thread(() -> {
				try {
					upgrade(socket);
				} catch (IOException | RuntimeException e) {
					closeQuietly(socket);
				} finally {
					shaking.release();
				}
			}, "ws-handshake");
			t.setDaemon(true);
			t.start();
		}
	}
	/** Reads one request head, answers it, and either upgrades the socket or drops it. */
	private void upgrade(Socket socket) throws IOException {
		socket.setSoTimeout(HANDSHAKE_TIMEOUT_MS);
		String head = readHead(socket);
		if (head == null) {
			reply(socket, WsHandshake.reject(400, "Bad Request"));
			return;
		}
		WsHandshake.Request request;
		try {
			request = WsHandshake.parse(head);
		} catch (ProtocolException e) {
			reply(socket, WsHandshake.reject(400, "Bad Request"));
			return;
		}
		String key = WsHandshake.key(request);
		if (!WsHandshake.upgrade(request) || key == null) {
			reply(socket, WsHandshake.reject(426, "Upgrade Required"));
			return;
		}
		byte[] response;
		try {
			response = WsHandshake.response(key);
		} catch (ProtocolException e) {
			// the key decodes to something other than 16 bytes
			reply(socket, WsHandshake.reject(400, "Bad Request"));
			return;
		}
		reply(socket, response);
		socket.setSoTimeout(0); // from here the reader thread owns the socket
		WsConnection conn = new WsConnection(socket);
		conn.start();
		synchronized (live) {
			if (!running) {
				conn.close(WsFrame.CLOSE_GOING_AWAY, "The host closed the game");
				return;
			}
			live.add(conn);
		}
		try {
			listener.joined(conn);
		} catch (RuntimeException e) {
			conn.close(WsFrame.CLOSE_GOING_AWAY, "listener failed");
			drop(conn);
		}
	}
	/** Reads bytes until the blank line that ends the head, CRLF or bare LF; null if it never comes. */
	static String readHead(Socket socket) throws IOException {
		InputStream in = socket.getInputStream();
		ByteArrayOutputStream buf = new ByteArrayOutputStream();
		int tail = 0; // how many trailing bytes are already part of the terminator
		while (true) {
			int b = in.read();
			if (b < 0) {
				return null; // the peer hung up mid-head
			}
			if (buf.size() >= MAX_HEAD) {
				return null; // no blank line arrived; stop before the head runs away
			}
			buf.write(b);
			tail = b == '\n' ? tail + 1 : b == '\r' ? tail : 0;
			if (tail >= 2) {
				byte[] all = buf.toByteArray();
				return new String(all, 0, all.length - tail, StandardCharsets.US_ASCII);
			}
		}
	}
	private void reply(Socket socket, byte[] bytes) {
		try {
			OutputStream out = socket.getOutputStream();
			out.write(bytes);
			out.flush();
		} catch (IOException ignored) {
			// the peer is already gone; the caller drops the socket either way
		}
	}
	private void drop(WsConnection conn) {
		synchronized (live) {
			live.remove(conn);
		}
	}
	private void closeQuietly(Socket socket) {
		try {
			socket.close();
		} catch (IOException ignored) {
			// nothing left to do with it
		}
	}
}