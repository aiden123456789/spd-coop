package spdcoop.loader;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.DoubleConsumer;
import java.util.stream.Stream;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;

/**
 * What is newer on the release page than here, and how to get it. The launcher, the game and each mod can be updated by itself, but what uses
 * each other and has changed goes together, or an old mod would call something that a new one does not have any more.
 *
 * <p>Nothing that is there is changed: an update is a whole new folder beside the last, and the next start is told to use that one.
 * {@code docs/08-updates.md} has the rest.
 */
final class Updates {
	static final String LAUNCHER = "launcher", GAME = "game", SHARED = "spdcoop-base", COOP = "spdcoop-client";
	/** Where the release is. Another one for tests, or empty for never. */
	static final String FROM = "spdcoop.updates";
	/** From the program that starts everything: which build it is, the folder that came with it, and what it can do itself. */
	static final String BUILD = "spdcoop.build", BASE = "spdcoop.base", SHELL = "spdcoop.shell";
	/** Read by spdcoop.launcher.Current. */
	static final String CURRENT = "current.properties";
	static final String PAGE = "https://github.com/brandoncamp16/spd-coop/releases/latest";
	private static final String RELEASE = PAGE + "/download/", LIST = "updates.properties", GAMES = "https://github.com/00-Evan/shattered-pixel-dungeon/releases/";
	private static final Duration PATIENCE = Duration.ofSeconds(3), DOWNLOAD = Duration.ofSeconds(30);
	private static final int LARGEST_LIST = 1 << 18;

	/** One jar of the release, and where in the release's own file it lies. */
	private record Item(String part, String path, String sha, long at, long packed, long size, boolean deflated) {}

	/** One line for the player. {@code with} are the names of those that come along. */
	record Row(String id, String name, String from, String to, List<String> with) {}

	/** What to start from now on. {@code game} is null if that is still the same. */
	record Done(Path files, GameLocator.Game game) {}

	private final HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(PATIENCE).build();
	private final String release;
	private final Properties list;
	private final List<Item> items = new ArrayList<>();

	private Path files;
	private String gameVersion;
	/** By part: its files here with their hashes, and what our own mods here are. */
	private final Map<String, Map<String, String>> here = new HashMap<>();
	private final Map<String, Requirements.Mod> mods = new HashMap<>();

	private Updates(String release, Properties list) throws IOException {
		this.release = release;
		this.list = list;
		for (int i = 0; list.containsKey("file." + i); i++) {
			String[] f = list.getProperty("file." + i).split("\\|");
			if (f.length != 7 || !f[1].matches("(lib|mods)/[A-Za-z0-9][A-Za-z0-9.+_-]*\\.jar") || !f[2].matches("[0-9a-f]{64}")) throw new IOException("A strange list of updates");
			items.add(new Item(f[0], f[1], f[2], Long.parseLong(f[3]), Long.parseLong(f[4]), Long.parseLong(f[5]), !f[6].equals("0")));
		}
		if (items.isEmpty() || !get("game.name").matches("[A-Za-z0-9][A-Za-z0-9._-]*\\.jar")) throw new IOException("A strange list of updates");
		if (release.equals(RELEASE) && !get("game.from").startsWith(GAMES)) throw new IOException("The game from a strange place");
	}

	private String get(String key) {
		String v = list.getProperty(key);
		if (v == null) throw new IllegalArgumentException("No " + key + " in the list of updates");
		return v;
	}

	// ---- asking

	/** Asks the release page. Null if it does not answer soon, or knows nothing newer than {@code files}. */
	static Updates find(Path files, GameLocator.Game game) {
		String from = System.getProperty(FROM, RELEASE);
		int build = Integer.getInteger(BUILD, 0);
		// One that somebody built for themselves is not older than a release.
		if (from.isEmpty() || build == 0 && from.equals(RELEASE)) return null;
		try {
			Updates u = new Updates(from, read(from));
			if (Integer.parseInt(u.get("build")) < build) return null;
			u.look(files, game);
			return u.rows().isEmpty() && !u.needsProgram() ? null : u;
		} catch (IOException | RuntimeException e) {
			System.out.println("No news about updates: " + e);
			return null;
		} catch (InterruptedException e) {
			return null;
		}
	}

	private static Properties read(String from) throws IOException, InterruptedException {
		HttpClient c = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(PATIENCE).build();
		HttpResponse<InputStream> r = c.send(HttpRequest.newBuilder(URI.create(from + LIST)).timeout(PATIENCE).build(), HttpResponse.BodyHandlers.ofInputStream());
		try (InputStream in = r.body()) {
			if (r.statusCode() != 200) throw new IOException("The page answered with " + r.statusCode());
			byte[] all = in.readNBytes(LARGEST_LIST);
			Properties p = new Properties();
			p.load(new ByteArrayInputStream(all));
			return p;
		}
	}

	/** Takes stock of what is here. */
	private void look(Path files, GameLocator.Game game) throws IOException {
		this.files = files;
		gameVersion = game != null ? game.version() : Download.VERSION;
		here.clear();
		mods.clear();
		for (String folder : List.of("lib", "mods")) {
			try (Stream<Path> all = Files.list(files.resolve(folder))) {
				for (Path jar : all.filter(p -> p.toString().endsWith(".jar")).toList()) {
					String part = LAUNCHER;
					if (folder.equals("mods")) {
						Requirements.Mod m = Requirements.one(jar);
						part = m == null ? jar.getFileName().toString() : m.id();
						if (m != null) mods.put(part, m);
					}
					here.computeIfAbsent(part, x -> new TreeMap<>()).put(folder + "/" + jar.getFileName(), GameLocator.sha256(jar));
				}
			}
		}
	}

	// ---- what is new

	private Map<String, Map<String, String>> there() {
		Map<String, Map<String, String>> out = new HashMap<>();
		for (Item i : items) out.computeIfAbsent(i.part, x -> new TreeMap<>()).put(i.path, i.sha);
		return out;
	}

	private Set<String> changed() {
		Map<String, Map<String, String>> there = there();
		Set<String> all = new TreeSet<>(here.keySet()), out = new TreeSet<>();
		all.addAll(there.keySet());
		for (String part : all) if (!there.getOrDefault(part, Map.of()).equals(here.getOrDefault(part, Map.of()))) out.add(part);
		if (newer(get("game.version"), gameVersion)) out.add(GAME);
		return out;
	}

	private Set<String> needs(String part) {
		Set<String> out = new HashSet<>();
		String says = list.getProperty("part." + part + ".needs", "");
		if (!says.isEmpty()) out.addAll(List.of(says.split(",")));
		if (mods.containsKey(part)) out.addAll(mods.get(part).needs()); // what it needed until now counts too
		if (part.equals(LAUNCHER) || out.remove("shatteredpd")) out.add(GAME); // the launcher knows which game is the right one
		return out;
	}

	/** These, and every changed part that is tied to them in either direction. */
	private Set<String> together(Set<String> start) {
		Set<String> changed = changed(), out = new TreeSet<>();
		Deque<String> next = new ArrayDeque<>(start);
		while (!next.isEmpty()) {
			String p = next.remove();
			if (!changed.contains(p) || !out.add(p)) continue;
			next.addAll(needs(p));
			for (String q : changed) if (needs(q).contains(p)) next.add(q);
		}
		return out;
	}

	/** Under which line a part is shown: a player does not know the pieces as mods. */
	private static String line(String part) {
		return switch (part) {
			case "spdcoop-api" -> SHARED;
			case "spdcoop-net", "spdcoop-server" -> COOP;
			default -> part;
		};
	}

	private String name(String id) {
		return switch (id) {
			case LAUNCHER -> "Launcher";
			case GAME -> "Shattered Pixel Dungeon";
			default -> list.getProperty("part." + id + ".name", mods.containsKey(id) ? mods.get(id).name() : id);
		};
	}

	/** Everything that can be updated: the launcher, the game, and then the mods by name. */
	List<Row> rows() {
		Set<String> ids = new LinkedHashSet<>();
		Set<String> changed = changed();
		for (String first : List.of(LAUNCHER, GAME)) if (changed.contains(first)) ids.add(first);
		changed.stream().map(Updates::line).filter(i -> !ids.contains(i)).distinct().sorted((a, b) -> name(a).compareToIgnoreCase(name(b))).forEach(ids::add);
		List<Row> out = new ArrayList<>();
		for (String id : ids) {
			List<String> with = together(parts(id)).stream().map(Updates::line).distinct().filter(o -> !o.equals(id)).map(this::name).sorted().toList();
			String to = id.equals(GAME) ? get("game.version") : id.equals(LAUNCHER) ? get("version") : list.getProperty("part." + id + ".version", "");
			String from = id.equals(GAME) ? gameVersion : mods.containsKey(id) ? mods.get(id).version() : "";
			out.add(new Row(id, name(id), from, to, with));
		}
		return out;
	}

	private Set<String> parts(String line) {
		Set<String> out = new TreeSet<>();
		for (String p : changed()) if (line(p).equals(line)) out.add(p);
		return out;
	}

	/** Whether the program that starts all this is too old. Only somebody who downloads it can change that. */
	boolean needsProgram() { return Integer.parseInt(list.getProperty("shell", "0")) > Integer.getInteger(SHELL, 0); }

	/** Whether version a is newer than version b, number by number. */
	static boolean newer(String a, String b) {
		String[] x = a.split("[^0-9]+"), y = b.split("[^0-9]+");
		for (int i = 0; i < Math.max(x.length, y.length); i++) {
			int p = i < x.length && !x[i].isEmpty() ? Integer.parseInt(x[i]) : 0, q = i < y.length && !y[i].isEmpty() ? Integer.parseInt(y[i]) : 0;
			if (p != q) return p > q;
		}
		return false;
	}

	// ---- getting it

	/** Gets these lines and what goes with them. A game goes to the first of {@code put} that takes it. {@code progress} is from 0 to 1. Takes its time. */
	Done get(Set<String> lines, List<Path> put, DoubleConsumer progress) throws IOException, InterruptedException {
		Set<String> start = new TreeSet<>();
		for (String l : lines) start.addAll(parts(l));
		Set<String> parts = together(start);
		List<Item> wanted = new ArrayList<>();
		for (Item i : items) if (parts.contains(i.part) && !i.sha.equals(here.getOrDefault(i.part, Map.of()).get(i.path))) wanted.add(i);
		long game = parts.contains(GAME) ? Long.parseLong(get("game.size")) : 0;
		double all = Math.max(1, game + wanted.stream().mapToLong(Item::packed).sum());

		GameLocator.Game got = null;
		if (game > 0) {
			Path jar = new Download(get("game.name"), URI.create(get("game.from")), get("game.sha256"), game).into(put, d -> progress.accept(d * game / all));
			got = new GameLocator.Game(jar.toAbsolutePath().normalize(), get("game.version"));
		}
		Path next = parts.size() == (game > 0 ? 1 : 0) ? files : folder(parts, wanted, game, all, progress);
		look(next, got != null ? got : new GameLocator.Game(null, gameVersion));
		return new Done(next, got);
	}

	/** A copy of the folder in use, with these parts as they are in the release. */
	private Path folder(Set<String> parts, List<Item> wanted, long before, double all, DoubleConsumer progress) throws IOException, InterruptedException {
		Path bundles = files.toAbsolutePath().getParent();
		Path fresh = Files.createTempDirectory(bundles, "new-");
		try {
			return folder(bundles, fresh, parts, wanted, before, all, progress);
		} finally {
			try (Stream<Path> left = Files.exists(fresh) ? Files.walk(fresh) : Stream.empty()) {
				for (Path p : left.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
			} catch (IOException e) {
				// a later start clears it away
			}
		}
	}

	private Path folder(Path bundles, Path fresh, Set<String> parts, List<Item> wanted, long before, double all, DoubleConsumer progress) throws IOException, InterruptedException {
		Map<String, String> holds = new TreeMap<>();
		for (String f : List.of("lib", "mods")) Files.createDirectories(fresh.resolve(f));
		long done = before;
		Map<String, Item> arrives = new LinkedHashMap<>();
		for (Item i : wanted) arrives.put(i.path, i);
		for (Item i : wanted) {
			long from = done;
			Files.write(fresh.resolve(i.path), fetch(i, n -> progress.accept((from + n) / all)));
			holds.put(i.path, i.sha);
			done += i.packed;
		}
		for (var part : here.entrySet()) {
			for (var f : part.getValue().entrySet()) {
				boolean stays = !parts.contains(part.getKey()) || items.stream().anyMatch(i -> i.path.equals(f.getKey()) && i.sha.equals(f.getValue()));
				if (!stays || arrives.containsKey(f.getKey())) continue;
				Files.copy(files.resolve(f.getKey()), fresh.resolve(f.getKey()));
				if (!GameLocator.sha256(fresh.resolve(f.getKey())).equals(f.getValue())) throw new IOException(f.getKey() + " has changed in the meantime.");
				holds.put(f.getKey(), f.getValue());
			}
		}
		String name = sha256(holds.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)).substring(0, 16);
		hold(bundles.resolve(name + ".used"));
		Path to = bundles.resolve(name);
		if (!Files.isDirectory(to)) move(fresh, to);
		else for (String f : holds.keySet()) if (Files.notExists(to.resolve(f)) || Files.size(to.resolve(f)) != Files.size(fresh.resolve(f))) Files.copy(fresh.resolve(f), to.resolve(f), StandardCopyOption.REPLACE_EXISTING);
		use(bundles, name, holds.keySet());
		return to;
	}

	/** A virus scanner may hold new files for a moment. */
	private static void move(Path fresh, Path to) throws IOException, InterruptedException {
		for (int i = 0; ; i++) {
			try {
				Files.move(fresh, to);
				return;
			} catch (IOException e) {
				if (i == 30) throw e;
				Thread.sleep(100);
			}
		}
	}

	/** Says that this folder is needed for as long as the program runs, as spdcoop.launcher.Unpack does. */
	private static void hold(Path lock) throws IOException {
		RandomAccessFile f = new RandomAccessFile(lock.toFile(), "rw");
		f.getChannel().lock(0, 1, true);
		HELD.add(f);
	}

	private static final List<RandomAccessFile> HELD = new ArrayList<>();

	/** For tests. */
	static void letGo() throws IOException {
		for (RandomAccessFile f : HELD) f.close();
		HELD.clear();
	}

	/** From the next start on it is this folder, as long as the program that starts it stays the same. */
	private void use(Path bundles, String name, Set<String> holds) throws IOException {
		StringBuilder s = new StringBuilder();
		s.append("on=").append(System.getProperty(BASE, "")).append("\nuse=").append(name).append("\nbuild=").append(get("build")).append('\n');
		int n = 0;
		for (String f : holds) s.append("file.").append(n++).append('=').append(Files.size(bundles.resolve(name).resolve(f))).append(' ').append(f).append('\n');
		Path part = Files.createTempFile(bundles, "current", ".part");
		Files.writeString(part, s);
		Files.move(part, bundles.resolve(CURRENT), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
	}

	/** One jar out of the middle of the release's file. */
	private byte[] fetch(Item i, DoubleConsumer progress) throws IOException, InterruptedException {
		HttpRequest ask = HttpRequest.newBuilder(URI.create(release + get("jar"))).timeout(DOWNLOAD).header("Range", "bytes=" + i.at + "-" + (i.at + i.packed - 1)).build();
		HttpResponse<InputStream> r = client.send(ask, HttpResponse.BodyHandlers.ofInputStream());
		try (InputStream in = r.body()) {
			if (r.statusCode() != 206) throw new IOException("The page answered with " + r.statusCode() + ".");
			long[] read = {0};
			InputStream counted = new FilterInputStream(in) {
				@Override public int read() throws IOException {
					int b = super.read();
					if (b >= 0) read[0]++;
					return b;
				}

				@Override public int read(byte[] to, int at, int most) throws IOException {
					int n = super.read(to, at, most);
					if (n > 0) progress.accept(read[0] += n);
					return n;
				}
			};
			ByteArrayOutputStream out = new ByteArrayOutputStream((int) i.size);
			InputStream plain = i.deflated ? new InflaterInputStream(counted, new Inflater(true)) : counted;
			byte[] some = new byte[1 << 16];
			for (int n; (n = plain.read(some)) >= 0; ) {
				out.write(some, 0, n);
				if (out.size() > i.size) break;
			}
			byte[] all = out.toByteArray();
			// Also when a newer release has taken the place of the one the list is from.
			if (!sha256(all).equals(i.sha)) throw new IOException("What arrived is not what was announced. There may be a newer version by now: start again.");
			return all;
		}
	}

	private static String sha256(byte[] b) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}
}
