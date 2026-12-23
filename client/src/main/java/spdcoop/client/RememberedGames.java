package spdcoop.client;

import com.watabou.utils.FileUtils;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Games joined before, remembered so that one press joins them again: their name, where they are and
 * when they were last played, newest first, at most eight. A password is never written down; it is
 * asked for whenever the game it belongs to asks for one.
 */
public final class RememberedGames {
	private static final String MAGIC = "spd-coop remembered";
	private static final int VERSION = 1, MOST = 8;
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d", Locale.ROOT);

	private static List<Game> games;

	private RememberedGames() {}

	/** One game that was joined, by the name its player gave it (or its address, when it had none). */
	public record Game(String name, String host, int port, long lastPlayed) {
		public String address() { return host + ":" + port; }
	}

	/** The games joined before, newest first. */
	public static List<Game> all() {
		if (games == null) {
			games = new ArrayList<>();
			Path file = save();
			if (Files.isRegularFile(file)) {
				try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
					if (in.readUTF().equals(MAGIC) && in.readInt() == VERSION) {
						int n = in.readInt();
						for (int i = 0; i < n; i++) {
							games.add(new Game(in.readUTF(), in.readUTF(), in.readInt(), in.readLong()));
						}
					}
				} catch (IOException e) {
					games.clear(); // a file this version cannot read is simply forgotten
				}
			}
		}
		return games;
	}

	/** Remembers a game that was just joined, moving it to the front when it is already there. */
	public static void played(String name, String host, int port) {
		List<Game> all = all();
		String old = null;
		for (Game g : all) {
			if (g.host().equals(host) && g.port() == port) { old = g.name(); break; }
		}
		all.removeIf(g -> g.host().equals(host) && g.port() == port);
		all.add(0, new Game(name.isEmpty() && old != null ? old : name, host, port, System.currentTimeMillis()));
		while (all.size() > MOST) all.remove(all.size() - 1);
		write(all);
	}

	/** Moves a remembered game to a new name, address or port. */
	public static void rename(Game old, String name, String host, int port) {
		List<Game> all = all();
		all.removeIf(g -> g.host().equals(old.host()) && g.port() == old.port());
		all.add(0, new Game(name, host, port, System.currentTimeMillis()));
		while (all.size() > MOST) all.remove(all.size() - 1);
		write(all);
	}

	/** Forgets a game that was joined before. */
	public static void forget(String host, int port) {
		List<Game> all = all();
		all.removeIf(g -> g.host().equals(host) && g.port() == port);
		write(all);
	}

	/** When a game was last played, in a few words: Today, Yesterday, or a day and possibly a year. */
	public static String playedWhen(long millis) {
		LocalDate day = java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault()).toLocalDate();
		LocalDate today = LocalDate.now();
		if (day.equals(today)) return "Today";
		if (day.equals(today.minusDays(1))) return "Yesterday";
		String when = DAY.format(day);
		return day.getYear() == today.getYear() ? when : when + ", " + day.getYear();
	}

	private static Path save() {
		return FileUtils.getFileHandle("multiplayer-games.dat").file().toPath().toAbsolutePath();
	}

	private static void write(List<Game> all) {
		Path file = save();
		try {
			Path temp = file.resolveSibling(file.getFileName() + ".new");
			try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temp)))) {
				out.writeUTF(MAGIC);
				out.writeInt(VERSION);
				out.writeInt(all.size());
				for (Game g : all) {
					out.writeUTF(g.name());
					out.writeUTF(g.host());
					out.writeInt(g.port());
					out.writeLong(g.lastPlayed());
				}
			}
			Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			// a game that cannot be written is simply not remembered
		}
	}
}