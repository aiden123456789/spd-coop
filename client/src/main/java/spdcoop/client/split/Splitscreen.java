package spdcoop.client.split;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.FileUtils;
import com.watabou.utils.GameSettings;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import spdcoop.api.Elsewhere;
import spdcoop.api.LocalPads;
import spdcoop.client.NetGame;

/**
 * Several players on one computer. The game can only show one hero, so every further player gets a window of their own:
 * this same installation once more, without a frame, beside this one. Each joins the same game over the usual connection.
 * This window reads all controllers and tells each other one what its player does with theirs. They end when it does,
 * because they watch the input pipe it holds open.
 */
public final class Splitscreen {
	/** What the other windows are told, each at the start of a line. */
	static final String JOIN = "JOIN", PAD = "PAD ", PANE = "PANE ", FRONT = "FRONT ";
	/** What they tell. Everything else they print goes to their log. */
	static final String TOLD = "SPLIT ", FOCUS = "FOCUS ", SHAKE = "SHAKE ", SOUND = "SOUND ";
	static final String PROPERTY = "spdcoop.split", INSIDE = "spdcoop.split.in", NAME = "SPDCOOP_SPLIT_NAME", HERO = "SPDCOOP_SPLIT_HERO", HOST = "SPDCOOP_SPLIT_HOST", PASSWORD = "SPDCOOP_SPLIT_PASSWORD";
	private static final String STACKED = "spdcoop_split_stacked", PLAYER = "spdcoop_split_name_", CLASS = "spdcoop_split_hero_";
	/** Seconds that none of the windows is in front before they stop covering the taskbar. One is not for a moment whenever the player goes to another. */
	private static final float AWAY = 0.3f;

	/** Another player's window. */
	private static final class Other {
		final Seats.Seat seat;
		final Process process;
		final int number;
		volatile boolean focused;
		String pad = "";

		Other(int number, Seats.Seat seat, Process process) {
			this.number = number;
			this.seat = seat;
			this.process = process;
		}

		void tell(String line) {
			try {
				OutputStream out = process.getOutputStream();
				out.write((line + "\n").getBytes(StandardCharsets.UTF_8));
				out.flush();
			} catch (IOException e) {
				// it has ended, which the next frame sees
			}
		}
	}

	static final Seats seats = new Seats();
	private static final List<Other> others = new ArrayList<>();
	private static final Ears ears = new Ears();
	/** The room there is for all, or null while this player has a window of their own. */
	private static Panes.Pane screen;
	/** The first player is in the game, so that others can come at once. */
	private static boolean joined;
	/** Counts the games, so that what was planned for one does not happen in the next. */
	private static int game;
	private static float away;
	private static boolean front;

	private Splitscreen() {}

	/** This is the window of a second, third or fourth player. */
	public static boolean guest() { return System.getProperty(PROPERTY) != null; }

	/** How many play on this computer. */
	public static int players() { return Math.max(1, seats.all.size()); }

	static boolean stacked() { return GameSettings.getBoolean(STACKED, false); }
	static void stacked(boolean on) { GameSettings.put(STACKED, on); }

	/** The next player to sit down, with the name and hero they had the last time. */
	static Seats.Seat sit() {
		int n = seats.all.size() + 1;
		Seats.Seat s = new Seats.Seat(seats.free(GameSettings.getString(PLAYER + n, "Player " + n), null), GameSettings.getString(CLASS + n, "WARRIOR"));
		seats.all.add(s);
		return s;
	}

	/** Remembers the names and heroes of everybody but the first, whose are kept elsewhere. */
	static void keep() {
		for (int i = 1; i < seats.all.size(); i++) {
			GameSettings.put(PLAYER + (i + 1), seats.all.get(i).name);
			GameSettings.put(CLASS + (i + 1), seats.all.get(i).hero);
		}
	}

	/** Shares out the window and opens a view for each of the others, if more than one play here. They wait for {@link #join}. */
	public static void begin(String host, int port, String password, String first) {
		if (guest()) return;
		stop();
		if (seats.all.size() < 2) return;
		seats.all.get(0).name = first;
		for (Seats.Seat s : seats.all) if (s != seats.all.get(0)) s.name = seats.free(s.name, s);
		int now = game;
		Gdx.app.postRunnable(() -> {
			if (now != game) return;
			widen();
			for (int i = 1; i < seats.all.size(); i++) {
				try {
					others.add(open(i + 1, seats.all.get(i), host, port, password));
				} catch (IOException e) {
					Game.reportException(e);
				}
			}
			if (others.isEmpty()) stop();
			else shareOut();
		});
	}

	/** One window for all, with this player's own in it. */
	private static void widen() {
		screen = SplitWindow.open(room -> {
			screen = room;
			shareOut();
		});
		LocalPads.mine = seats.all.get(0).pad;
		LocalPads.front = () -> front;
		front = true;
		away = 0;
		SplitWindow.front(true);
	}

	private static Other open(int number, Seats.Seat seat, String host, int port, String password) throws IOException {
		String game = System.getProperty("spdcoop.game");
		if (game == null) throw new IOException("Cannot find the game to open another window of");
		String own = System.getProperty("spdcoop.profile", ""), profile = (own.isEmpty() ? "" : own + "-") + "p" + number;
		settings(number, profile, seat);
		String java = Path.of(System.getProperty("java.home"), "bin", File.separatorChar == '\\' ? "java.exe" : "java").toString();
		String classPath = Stream.of(System.getProperty("java.class.path").split(File.pathSeparator))
				.map(p -> Path.of(p).toAbsolutePath().toString()).collect(Collectors.joining(File.pathSeparator));
		ProcessBuilder b = new ProcessBuilder(java, "-Xmx1g", "-D" + PROPERTY + "=" + screen.write(), "-D" + INSIDE + "=" + SplitWindow.in(), "-Dspdcoop.profile=" + profile,
				"-cp", classPath, "spdcoop.loader.Main", "--game", game);
		b.environment().put(NAME, seat.name);
		b.environment().put(HERO, seat.hero);
		b.environment().put(HOST, host + ":" + port);
		b.environment().put(PASSWORD, password);
		b.redirectErrorStream(true);
		Other o = new Other(number, seat, b.start());
		Thread t = new Thread(() -> read(o, number), "split-output-" + number);
		t.setDaemon(true);
		t.start();
		if (joined) o.tell(JOIN);
		return o;
	}

	/** Their window has a folder of its own for settings and progress, which starts out with this player's settings. */
	private static void settings(int number, String profile, Seats.Seat seat) throws IOException {
		Path mine = FileUtils.getFileHandle(GameSettings.DEFAULT_PREFS_FILE).file().toPath().toAbsolutePath();
		Path theirs = mine.getParent().resolveSibling("spd-coop-" + profile).resolve(mine.getFileName());
		Properties p = new Properties();
		boolean fresh = !Files.isRegularFile(theirs);
		if (Files.isRegularFile(fresh ? mine : theirs)) {
			try (InputStream in = Files.newInputStream(fresh ? mine : theirs)) {
				p.loadFromXML(in);
			}
		}
		if (fresh) p.remove("spdcoop_token"); // which would make them the same player
		// Nothing asks or explains at the start, and the first window has the music.
		for (String same : new String[] {"version", "intro", "spdcoop_tutorial_topics"}) {
			String is = switch (same) {
				case "version" -> Integer.toString(Game.versionCode);
				case "intro" -> "false";
				default -> GameSettings.getString(same, "", 4000);
			};
			p.setProperty(same, is);
		}
		p.setProperty("music", "false");
		p.setProperty("spdcoop_better_soundtrack", "false");
		p.setProperty("fullscreen", "false");
		p.setProperty("window_maximized", "false");
		Files.createDirectories(theirs.getParent());
		Path next = theirs.resolveSibling(theirs.getFileName() + ".new");
		try (OutputStream out = Files.newOutputStream(next)) {
			p.storeToXML(out, null);
		}
		Files.move(next, theirs, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
	}

	private static void read(Other o, int number) {
		try {
			Files.createDirectories(Path.of("logs"));
			try (BufferedReader in = new BufferedReader(new InputStreamReader(o.process.getInputStream(), StandardCharsets.UTF_8));
					PrintWriter log = new PrintWriter(Files.newBufferedWriter(Path.of("logs", "player-" + number + ".log")), true)) {
				for (String line; (line = in.readLine()) != null; ) {
					if (line.startsWith(TOLD + FOCUS)) o.focused = line.endsWith("1");
					else if (line.startsWith(TOLD + SHAKE)) {
						String[] s = line.substring((TOLD + SHAKE).length()).split(" ");
						float strength = Float.parseFloat(s[0]);
						int ms = Integer.parseInt(s[1]);
						Gdx.app.postRunnable(() -> LocalPads.rumble.shake(o.seat.pad, strength, ms));
					} else if (line.startsWith(TOLD + SOUND)) {
						String[] s = line.substring((TOLD + SOUND).length()).split(" ", 4);
						float left = Float.parseFloat(s[0]), right = Float.parseFloat(s[1]), pitch = Float.parseFloat(s[2]);
						Gdx.app.postRunnable(() -> play(o, s[3], left, right, pitch));
					} else log.println(line);
				}
			}
		} catch (IOException | NumberFormatException e) {
			// the process ended
		}
	}

	/** This player is in the game's lobby, so the others may come. */
	public static void join() {
		joined = true;
		for (Other o : others) o.tell(JOIN);
	}

	/** Which player's sound is being played here. */
	private static int whose = 1;

	/** Whether this window is to play a sound, and it is not one that everybody has heard already. */
	public static boolean hears(Object id) { return others.isEmpty() || ears.fresh(whose, id, System.currentTimeMillis()); }

	private static void play(Other o, String id, float left, float right, float pitch) {
		whose = o.number;
		Elsewhere.sounds = NetGame.active() && NetGame.floorOf(o.seat.name) != Dungeon.depth;
		try {
			Sample.INSTANCE.play(id, left, right, pitch);
		} finally {
			whose = 1;
			Elsewhere.sounds = false;
		}
	}

	/** Called on every frame of the first player's window. */
	public static void frame() {
		if (others.isEmpty()) return;
		if (others.removeIf(o -> !o.process.isAlive())) {
			if (others.isEmpty()) {
				stop();
				return;
			}
			shareOut();
		}
		List<LocalPads.Pad> pads = LocalPads.all.get();
		if (seats.replug(pads)) LocalPads.mine = seats.all.get(0).pad;
		Map<Integer, LocalPads.Pad> by = new HashMap<>();
		for (LocalPads.Pad p : pads) by.put(p.id(), p);
		boolean looking = SplitWindow.focused();
		for (Other o : others) looking |= o.focused;
		away = looking ? 0 : away + Game.elapsed;
		boolean was = front;
		front = away < AWAY;
		SplitWindow.front(front);
		for (Other o : others) {
			if (front != was) o.tell(FRONT + (front ? 1 : 0));
			String line = PadLine.write(by.get(o.seat.pad));
			if (!line.equals(o.pad)) o.tell(PAD + (o.pad = line));
		}
	}

	/** Whoever is left gets the room of those who have gone. */
	private static void shareOut() {
		if (others.isEmpty()) return;
		List<Panes.Pane> panes = Panes.share(screen, others.size() + 1, stacked());
		SplitWindow.place(panes.get(0));
		for (int i = 0; i < others.size(); i++) others.get(i).tell(PANE + panes.get(i + 1).write());
	}

	/** Closes the other windows, and gives this one its place back. */
	public static void stop() {
		if (guest()) return;
		List<Process> going = others.stream().map(o -> o.process).toList();
		for (Other o : others) {
			try {
				o.process.getOutputStream().close(); // it ends itself when its input does
			} catch (IOException e) {
				// already gone
			}
			o.process.onExit().orTimeout(10, TimeUnit.SECONDS).exceptionally(e -> { o.process.destroy(); return o.process; });
		}
		others.clear();
		game++;
		joined = false;
		LocalPads.mine = LocalPads.ANY;
		LocalPads.front = null;
		if (screen == null) return;
		screen = null;
		// A window of its own is safe for GLFW only once no other process has a part in it.
		long until = System.currentTimeMillis() + 3000;
		Gdx.app.postRunnable(new Runnable() {
			@Override public void run() {
				if (screen != null) return; // the next game has the same window
				if (going.stream().anyMatch(Process::isAlive) && System.currentTimeMillis() < until) Gdx.app.postRunnable(this);
				else SplitWindow.restore();
			}
		});
	}
}
