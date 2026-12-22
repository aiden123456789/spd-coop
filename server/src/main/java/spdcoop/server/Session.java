package spdcoop.server;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import spdcoop.net.Codec;
import spdcoop.net.Message;
import spdcoop.net.ProtocolException;
import spdcoop.server.ws.WsConnection;

/**
 * One connected player: an id, a name, the socket half that sends and the inbox half that receives.
 * Inert until the caller sends to it or calls {@link #take()}; it never touches the game.
 */
public final class Session {
	private final int id;
	private final String name;
	private final WsConnection conn;
	private boolean lost;

	public Session(int id, String name, WsConnection conn) {
		if (conn == null) {
			throw new IllegalArgumentException("conn");
		}
		if (name == null) {
			throw new IllegalArgumentException("name");
		}
		if (id < 0) {
			throw new IllegalArgumentException("id");
		}
		this.id = id;
		this.name = name;
		this.conn = conn;
	}

	public int id() {
		return id;
	}

	public String name() {
		return name;
	}

	public WsConnection conn() {
		return conn;
	}

	/** Rule 4/5: exactly one BINARY frame per message, same IOException rethrown after marking lost. */
	public void send(Message m) throws IOException {
		if (m == null) {
			throw new NullPointerException("m");
		}
		byte[] payload = Codec.encode(m);
		try {
			conn.send(payload);
		} catch (IOException e) {
			lost = true;
			throw e;
		}
	}

	/**
	 * Rule 6/7: one drain, decode in arrival order, stop at the first bad payload. Never throws.
	 * Nothing after a bad payload is ever handed out, even when it arrives in a later drain.
	 */
	public List<Message> take() {
		if (lost) return new ArrayList<>();
		List<byte[]> frames = new ArrayList<>();
		conn.drain(frames);
		List<Message> out = new ArrayList<>();
		for (byte[] frame : frames) {
			try {
				out.add(Codec.decode(frame));
			} catch (ProtocolException e) {
				lost = true;
				break;
			}
		}
		return out;
	}

	/** Rule 8: sticky, and also true while the connection reports itself closed. */
	public boolean lost() {
		return lost || conn.closed();
	}

	/** Rule 9: delegates, sticky lost flag, never throws. */
	public void close(int code, String reason) {
		lost = true;
		conn.close(code, reason);
	}
}
