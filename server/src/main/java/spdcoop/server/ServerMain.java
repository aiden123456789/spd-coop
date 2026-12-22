package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import java.io.IOException;
import java.net.InetAddress;
import java.nio.file.Path;
import spdcoop.api.Difficulty;
import spdcoop.realtime.Settings;
import spdcoop.server.headless.Stage;

/**
 * Starts a server with no window. The loader runs it through {@code --headless}, which is what
 * empties the drawing code. The password comes from the environment, so that it never shows in
 * the system's process list.
 */
public final class ServerMain {
	/** Printed with the port once players can connect. */
	public static final String READY = "SPDCOOP SERVER READY ";
	private static final String FAILED = "Could not open port ";
	public static final String PASSWORD = "SPDCOOP_PASSWORD";
	/** What the game is called in the list of games. Without it the game is private. */
	public static final String ROOM = "SPDCOOP_ROOM";
	public static final int DEFAULT_PORT = 25570;

	private ServerMain() {}

	public static void main(String[] args) {
		int port = Integer.getInteger("spdcoop.port", DEFAULT_PORT);
		// Only this computer can connect unless the player asked to be reachable.
		boolean open = Boolean.getBoolean("spdcoop.open");
		Stage.boot();
		if ("EASY".equals(System.getProperty("spdcoop.difficulty"))) Settings.chooseDifficulty(Difficulty.EASY);
		try {
			GameServer server = new GameServer(port, open ? null : InetAddress.getLoopbackAddress(),
					System.getenv(PASSWORD), Long.getLong("spdcoop.seed", DungeonSeed.randomSeed()),
					Path.of(System.getProperty("spdcoop.save", "saves/multiplayer.dat")), !Boolean.getBoolean("spdcoop.new"));
			String room = System.getenv(ROOM);
			if (room != null) server.list(room);
			if (Boolean.getBoolean("spdcoop.child")) stopWithParent(server);
			System.out.println(READY + server.port());
			server.run();
			System.exit(0);
		} catch (IOException e) {
			boolean save = e.getMessage() != null && e.getMessage().startsWith("The saved game");
			System.err.println(save ? e.getMessage() : FAILED + port + ": " + e.getMessage());
			System.exit(3);
		}
	}

	/** The window that started this process holds its input open; when that ends, so does the game. */
	private static void stopWithParent(GameServer server) {
		Thread t = new Thread(() -> {
			try {
				while (System.in.read() >= 0) { }
			} catch (IOException e) {
				// the same as the end of the input
			}
			server.stop();
		}, "parent-watch");
		t.setDaemon(true);
		t.start();
	}
}
