package spdcoop.loader;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Against a release page of its own. */
class UpdatesTest {
	private static final byte[] GAME = "a newer game".getBytes(StandardCharsets.UTF_8);

	@TempDir Path dir;
	private HttpServer server;
	private String page;
	private Path files;
	private byte[] release = {};
	private String list = "";
	private int status = 206;
	/** What the release has, by path. */
	private final Map<String, byte[]> there = new TreeMap<>();
	private final Map<String, String> needs = Map.of("spdcoop-base", "shatteredpd,launcher", "spdcoop-client", "spdcoop-base,spdcoop-server", "spdcoop-server", "spdcoop-base",
			"spdcoop-soundtrack", "spdcoop-base", "spdcoop-quickslots", "spdcoop-base");

	@BeforeEach void start() throws Exception {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		page = "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort() + "/";
		server.createContext("/", x -> {
			String range = x.getRequestHeaders().getFirst("Range");
			byte[] all = x.getRequestURI().getPath().endsWith("updates.properties") ? list.getBytes(StandardCharsets.UTF_8) : x.getRequestURI().getPath().endsWith("game.jar") ? GAME : release;
			int code = 200;
			if (range != null) {
				String[] ends = range.substring("bytes=".length()).split("-");
				all = Arrays.copyOfRange(all, Integer.parseInt(ends[0]), Integer.parseInt(ends[1]) + 1);
				code = status;
			}
			x.sendResponseHeaders(code, all.length);
			x.getResponseBody().write(all);
			x.close();
		});
		server.start();
		System.setProperty(Updates.FROM, page);
		System.setProperty(Updates.BUILD, "5");
		System.setProperty(Updates.BASE, "0123456789abcdef");
		System.setProperty(Updates.SHELL, "1");
		files = dir.resolve("bundles/0123456789abcdef");
		put("lib/loader.jar", "launcher 1".getBytes(StandardCharsets.UTF_8));
		for (String id : needs.keySet()) put("mods/" + id + ".jar", mod(id, "1"));
	}

	@AfterEach void end() throws IOException {
		Updates.letGo();
		server.stop(0);
		for (String p : List.of(Updates.FROM, Updates.BUILD, Updates.BASE, Updates.SHELL)) System.clearProperty(p);
	}

	/** The same here and there. */
	private void put(String path, byte[] what) throws IOException {
		Files.createDirectories(files.resolve(path).getParent());
		Files.write(files.resolve(path), what);
		there.put(path, what);
	}

	private byte[] mod(String id, String content) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (ZipOutputStream z = new ZipOutputStream(out)) {
			for (String[] f : new String[][] {{"fabric.mod.json", "{\"schemaVersion\":1,\"id\":\"" + id + "\",\"version\":\"0.3.0\",\"name\":\"N " + id + "\",\"depends\":{\""
					+ String.join("\":\"*\",\"", needs.get(id).replace(",launcher", "").split(",")) + "\":\"*\"}}"}, {"content", content}}) {
				ZipEntry e = new ZipEntry(f[0]);
				e.setTime(0);
				z.putNextEntry(e);
				z.write(f[1].getBytes(StandardCharsets.UTF_8));
			}
		}
		return out.toByteArray();
	}

	private void publish(int build, String gameVersion) throws Exception {
		ByteArrayOutputStream jar = new ByteArrayOutputStream();
		jar.write(new byte[17]);
		StringBuilder s = new StringBuilder("build=" + build + "\nshell=1\nversion=0.4.0\njar=r.jar\ngame.version=" + gameVersion + "\ngame.name=game.jar\ngame.from=" + page + "game.jar\ngame.size="
				+ GAME.length + "\ngame.sha256=" + hash(GAME) + "\n");
		for (var e : needs.entrySet()) s.append("part." + e.getKey() + ".needs=" + e.getValue() + "\npart." + e.getKey() + ".name=N " + e.getKey() + "\npart." + e.getKey() + ".version=0.4.0\n");
		int n = 0;
		for (var e : there.entrySet()) {
			Deflater d = new Deflater(9, true);
			d.setInput(e.getValue());
			d.finish();
			byte[] small = new byte[e.getValue().length + 100];
			int packed = d.deflate(small);
			String part = e.getKey().startsWith("lib/") ? "launcher" : e.getKey().substring("mods/".length(), e.getKey().length() - ".jar".length());
			s.append("file." + n++ + "=" + String.join("|", part, e.getKey(), hash(e.getValue()), "" + jar.size(), "" + packed, "" + e.getValue().length, "8") + "\n");
			jar.write(small, 0, packed);
		}
		release = jar.toByteArray();
		list = s.toString();
	}

	private String hash(byte[] b) throws IOException { return GameLocator.sha256(Files.write(dir.resolve("hashed"), b)); }

	private Updates find() { return Updates.find(files, new GameLocator.Game(dir.resolve("old.jar"), "4.0.4")); }

	private static List<String> ids(Updates u) { return u.rows().stream().map(Updates.Row::id).toList(); }

	@Test void nothingNewIsNothingToAskAbout() throws Exception {
		publish(6, "4.0.4");
		assertNull(find());
		there.put("mods/spdcoop-soundtrack.jar", mod("spdcoop-soundtrack", "2"));
		publish(4, "4.0.4"); // older than this one
		assertNull(find());
		publish(6, "4.0.4");
		System.setProperty(Updates.FROM, "");
		assertNull(find());
		System.setProperty(Updates.FROM, page);
		assertNotNull(find());
		server.stop(0);
		assertNull(find()); // offline
	}

	@Test void oneModAloneAndThenTheRest() throws Exception {
		there.put("mods/spdcoop-soundtrack.jar", mod("spdcoop-soundtrack", "2"));
		there.put("mods/spdcoop-quickslots.jar", mod("spdcoop-quickslots", "2"));
		publish(6, "4.0.4");
		Updates u = find();
		assertEquals(List.of("spdcoop-quickslots", "spdcoop-soundtrack"), ids(u));
		assertEquals(new Updates.Row("spdcoop-soundtrack", "N spdcoop-soundtrack", "0.3.0", "0.4.0", List.of()), u.rows().get(1));
		double[] last = {0};
		Updates.Done done = u.get(Set.of("spdcoop-soundtrack"), List.of(dir.resolve("game")), d -> last[0] = d);
		assertNull(done.game());
		assertEquals(1, last[0], 0.001);
		assertArrayEquals(there.get("mods/spdcoop-soundtrack.jar"), Files.readAllBytes(done.files().resolve("mods/spdcoop-soundtrack.jar")));
		assertArrayEquals(mod("spdcoop-quickslots", "1"), Files.readAllBytes(done.files().resolve("mods/spdcoop-quickslots.jar")));
		assertArrayEquals(mod("spdcoop-soundtrack", "1"), Files.readAllBytes(files.resolve("mods/spdcoop-soundtrack.jar")), "the old folder stays as it was");
		assertEquals(List.of("spdcoop-quickslots"), ids(u));

		// The next start uses that folder, and still knows about the other.
		Properties p = new Properties();
		try (var in = Files.newInputStream(dir.resolve("bundles/" + Updates.CURRENT))) { p.load(in); }
		assertEquals(done.files().getFileName().toString(), p.getProperty("use"));
		assertEquals("0123456789abcdef", p.getProperty("on"));
		assertEquals("6", p.getProperty("build"));
		assertTrue(p.containsKey("file.5") && !p.containsKey("file.6"));
		files = done.files();
		System.setProperty(Updates.BUILD, "6");
		u = find();
		assertEquals(List.of("spdcoop-quickslots"), ids(u));
		files = u.get(Set.of("spdcoop-quickslots"), List.of(), d -> {}).files();
		assertNull(find());
	}

	@Test void whatUsesEachOtherGoesTogether() throws Exception {
		for (String id : List.of("spdcoop-base", "spdcoop-server", "spdcoop-soundtrack")) there.put("mods/" + id + ".jar", mod(id, "2"));
		publish(6, "4.0.4");
		Updates u = find();
		// The server is a piece of the co-op mod.
		assertEquals(List.of("spdcoop-base", "spdcoop-client", "spdcoop-soundtrack"), ids(u));
		assertEquals(List.of("N spdcoop-client", "N spdcoop-soundtrack"), u.rows().get(0).with());
		u.get(Set.of("spdcoop-soundtrack"), List.of(), d -> {});
		assertEquals(List.of(), u.rows());
	}

	@Test void theGameComesWithTheModsForIt() throws Exception {
		there.put("lib/loader.jar", "launcher 2".getBytes(StandardCharsets.UTF_8));
		there.put("mods/spdcoop-base.jar", mod("spdcoop-base", "2"));
		publish(6, "4.1.0");
		Updates u = find();
		assertEquals(List.of("launcher", "game", "spdcoop-base"), ids(u));
		assertEquals("4.0.4", u.rows().get(1).from());
		assertEquals("4.1.0", u.rows().get(1).to());
		Updates.Done done = u.get(Set.of("game"), List.of(dir.resolve("game")), d -> {});
		assertEquals("4.1.0", done.game().version());
		assertArrayEquals(GAME, Files.readAllBytes(done.game().jar()));
		assertEquals("launcher 2", Files.readString(done.files().resolve("lib/loader.jar")));
		assertEquals(List.of(), u.rows());
	}

	@Test void modsComeAndGo() throws Exception {
		there.remove("mods/spdcoop-quickslots.jar");
		publish(6, "4.0.4");
		Updates.Done done = find().get(Set.of("spdcoop-quickslots"), List.of(), d -> {});
		assertFalse(Files.exists(done.files().resolve("mods/spdcoop-quickslots.jar")));
		assertTrue(Files.exists(done.files().resolve("mods/spdcoop-soundtrack.jar")));
	}

	@Test void whatIsWrongChangesNothing() throws Exception {
		there.put("mods/spdcoop-soundtrack.jar", mod("spdcoop-soundtrack", "2"));
		publish(6, "4.0.4");
		Updates u = find();
		Arrays.fill(release, (byte) 3); // a newer release took its place
		assertThrows(IOException.class, () -> u.get(Set.of("spdcoop-soundtrack"), List.of(), d -> {}));
		publish(6, "4.0.4");
		status = 200;
		assertThrows(IOException.class, () -> u.get(Set.of("spdcoop-soundtrack"), List.of(), d -> {}));
		assertFalse(Files.exists(dir.resolve("bundles/" + Updates.CURRENT)));
		assertEquals(List.of("spdcoop-soundtrack"), ids(u));
		try (Stream<Path> all = Files.list(dir.resolve("bundles"))) {
			assertTrue(all.allMatch(p -> p.equals(files)));
		}
		list = list.replace("mods/spdcoop-base.jar", "mods/../../base.jar");
		assertNull(find());
	}
}
