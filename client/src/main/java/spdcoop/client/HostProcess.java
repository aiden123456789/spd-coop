package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.watabou.utils.FileUtils;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import spdcoop.api.Difficulty;
import spdcoop.realtime.Settings;
import spdcoop.server.GameServer;
import spdcoop.server.RunSave;
import spdcoop.server.ServerMain;

/**
 * The server behind "Host game": a second, windowless copy of this same installation. It ends when
 * this window does, because it watches the input pipe this process holds open.
 */
final class HostProcess {
	private static final int START_SECONDS = 60;
	private static Process process;
	/** The last server that was told to stop. */
	private static Process ending;
	/** The server goes on with a run from one of this player's slots. */
	private static boolean alone;
	/** The seed of the dungeon that it goes on with, or 0 for a new one. */
	private static volatile long run;

	private HostProcess() {}

	/** Starts the server and returns the port once players can connect. With a name for {@code room} it is listed. Blocks; not for the drawing thread. */
	static int start(int port, String password, boolean open, String room, boolean fresh) throws IOException {
		return start(port, password, open, room, fresh, save(), null, "");
	}

	/** The same for a run that this player has played alone so far, on this computer only. {@code folder} is its slot, and {@code others} where the heroes of the others are kept. */
	static int start(Path folder, Path others, String name) throws IOException {
		return start(0, "", false, "", false, others, folder, name);
	}

	private static int start(int port, String password, boolean open, String room, boolean fresh, Path save, Path solo, String name) throws IOException {
		Process before;
		synchronized (HostProcess.class) { before = ending; }
		stop();
		try {
			// The last game may still be writing its save.
			if (before != null) before.waitFor(10, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			throw new IOException("Cancelled");
		}
		String game = System.getProperty("spdcoop.game");
		if (game == null) throw new IOException("Cannot find the game to host with");
		run = solo != null ? Dungeon.seed : fresh ? 0 : RunSave.seed(save);
		String java = Path.of(System.getProperty("java.home"), "bin", File.separatorChar == '\\' ? "java.exe" : "java").toString();
		String classPath = Stream.of(System.getProperty("java.class.path").split(File.pathSeparator))
				.map(p -> Path.of(p).toAbsolutePath().toString()).collect(Collectors.joining(File.pathSeparator));
		ProcessBuilder b = new ProcessBuilder(java, "-Xmx512m", "-Dspdcoop.port=" + port, "-Dspdcoop.open=" + open,
				"-Dspdcoop.child=true", "-Dspdcoop.new=" + fresh, "-Dspdcoop.save=" + save, "-Dspdcoop.difficulty=" + Settings.chosenDifficulty().name(), "-cp", classPath, "spdcoop.loader.Main",
				"--game", game, "--headless", "spdcoop.server.ServerMain");
		if (solo != null) b.command().add(1, "-Dspdcoop.solo=" + solo);
		b.environment().put(ServerMain.NAME, name);
		b.environment().put(ServerMain.PASSWORD, password);
		b.environment().put(ServerMain.ROOM, room);
		b.environment().put(ServerMain.HOST, GameServer.fingerprint(Identity.token()));
		b.redirectErrorStream(true);
		Process p = b.start();
		synchronized (HostProcess.class) {
			process = p;
			alone = solo != null;
		}
		CompletableFuture<Integer> ready = new CompletableFuture<>();
		Thread t = new Thread(() -> read(p, ready), "host-output");
		t.setDaemon(true);
		t.start();
		try {
			return ready.get(START_SECONDS, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			stop();
			throw new IOException("Cancelled");
		} catch (java.util.concurrent.ExecutionException e) {
			stop();
			throw new IOException(e.getCause().getMessage());
		} catch (java.util.concurrent.TimeoutException e) {
			stop();
			throw new IOException("The server took too long to start. See logs/server.log");
		}
	}

	/** Where the hosted run is saved, among this player's own saves. */
	static Path save() { return FileUtils.getFileHandle("multiplayer.dat").file().toPath().toAbsolutePath(); }

	/** Copies the server's output to a file, for bug reports, and watches for the ready line. */
	private static void read(Process p, CompletableFuture<Integer> ready) {
		String last = "";
		try {
			Files.createDirectories(Path.of("logs"));
			try (BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8));
					PrintWriter log = new PrintWriter(Files.newBufferedWriter(Path.of("logs", "server.log")), true)) {
				for (String line; (line = in.readLine()) != null; ) {
					log.println(line);
					if (line.startsWith(ServerMain.READY)) ready.complete(Integer.parseInt(line.substring(ServerMain.READY.length()).trim()));
					else if (line.startsWith("Could not open port") || line.startsWith("The saved game")) last = line;
				}
			}
		} catch (IOException e) {
			// the process ended
		}
		ready.completeExceptionally(new IOException(last.isEmpty() ? "The server did not start. See logs/server.log" : last));
	}

	static long run() { return run; }

	/** Whether this window's own server is running. */
	static synchronized boolean running() { return process != null; }

	/** Tells it that the player picked another difficulty. */
	static synchronized void difficulty(Difficulty d) {
		if (process == null) return;
		try {
			process.getOutputStream().write((ServerMain.DIFFICULTY + d.name() + "\n").getBytes(StandardCharsets.UTF_8));
			process.getOutputStream().flush();
		} catch (IOException e) {
			// it is ending, and the game with it
		}
	}

	static synchronized void stop() {
		if (process == null) return;
		Process p = ending = process;
		process = null;
		try {
			p.getOutputStream().close(); // the server ends itself when its input does
		} catch (IOException e) {
			// already gone
		}
		p.onExit().orTimeout(10, TimeUnit.SECONDS).exceptionally(e -> { p.destroy(); return p; });
	}

	/** Waits until the last server has written this player's own run back to its slot, if that is what it had. */
	static void settle() {
		Process p;
		synchronized (HostProcess.class) {
			if (!alone || ending == null) return;
			alone = false;
			p = ending;
		}
		try {
			p.waitFor(5, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	/** This computer's addresses on local networks, for telling friends where to connect. */
	static List<String> addresses() {
		List<String> out = new ArrayList<>();
		try {
			for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
				if (!n.isUp() || n.isLoopback() || n.isVirtual()) continue;
				for (InetAddress a : Collections.list(n.getInetAddresses()))
					if (a instanceof Inet4Address && a.isSiteLocalAddress()) out.add(a.getHostAddress());
			}
		} catch (IOException e) {
			// no addresses to show
		}
		return out;
	}
}
