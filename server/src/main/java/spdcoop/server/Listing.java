package spdcoop.server;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import spdcoop.net.Codec;
import spdcoop.net.Messages;
import spdcoop.net.Messages.Games.Game;
import spdcoop.net.ProtocolException;
import spdcoop.net.WsFrame;
import spdcoop.server.ws.WsConnection;

/**
 * Tells whoever asks which games there are. Every game is a server of its own, on its own port; the one
 * that is asked asks the others on this computer. That takes a while, so it has a thread for it.
 */
public final class Listing implements AutoCloseable {
	/** How long the others' answers are good for. */
	private static final long FRESH_MS = 2_000;
	private static final int NEIGHBOUR_MS = 1_000, MOST_ASKING = 16;

	private final int[] beside;
	/** One thread, so that a crowd of questions costs the neighbours one. */
	private final ThreadPoolExecutor worker = new ThreadPoolExecutor(1, 1, 5, TimeUnit.SECONDS, new ArrayBlockingQueue<>(MOST_ASKING), r -> {
		Thread t = new Thread(r, "game-list");
		t.setDaemon(true);
		return t;
	});
	private List<Game> others = List.of();
	private long askedAt;

	Listing(int... beside) {
		this.beside = beside.clone();
		worker.allowCoreThreadTimeOut(true);
	}

	void answer(WsConnection conn, List<Game> own, boolean all) {
		try {
			worker.execute(() -> {
				List<Game> games = new ArrayList<>(own);
				if (all) games.addAll(others());
				try {
					conn.send(Codec.encode(new Messages.Games(games)));
				} catch (IOException e) {
					// already gone
				}
				conn.close(WsFrame.CLOSE_NORMAL, "");
			});
		} catch (RejectedExecutionException e) {
			conn.close(WsFrame.CLOSE_POLICY, "busy");
		}
	}

	private List<Game> others() {
		long now = System.nanoTime() / 1_000_000;
		if (askedAt != 0 && now - askedAt < FRESH_MS) return others;
		List<Game> found = new ArrayList<>();
		for (int port : beside) {
			try {
				found.addAll(ask("127.0.0.1", port, false, NEIGHBOUR_MS));
			} catch (IOException e) {
				// not running just now
			}
		}
		others = found;
		askedAt = System.nanoTime() / 1_000_000;
		return found;
	}

	@Override public void close() { worker.shutdownNow(); }

	/** Asks the server at an address which games may be seen there. Blocks; not for the drawing thread. */
	public static List<Game> ask(String host, int port, boolean all, int timeoutMs) throws IOException {
		WsConnection c = WsConnection.connect(host, port, timeoutMs);
		try {
			c.send(Codec.encode(new Messages.Look(all)));
			long end = System.nanoTime() + timeoutMs * 1_000_000L;
			while (System.nanoTime() < end) {
				boolean closed = c.closed(); // before looking, so that a last message is not missed
				byte[] answer = c.poll();
				if (answer != null) {
					if (Codec.decode(answer) instanceof Messages.Games g) return g.games();
					throw new IOException("This server uses a different version of the mod");
				}
				if (closed) throw new IOException(c.closeReason().equals("busy") ? "The server is busy. Try again" : "This server uses a different version of the mod");
				Thread.sleep(5);
			}
			throw new java.net.SocketTimeoutException();
		} catch (ProtocolException e) {
			throw new IOException("This server uses a different version of the mod");
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException("Cancelled");
		} finally {
			c.close(WsFrame.CLOSE_NORMAL, "");
		}
	}
}
