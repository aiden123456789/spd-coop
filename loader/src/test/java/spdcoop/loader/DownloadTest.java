package spdcoop.loader;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Against a server of its own. */
class DownloadTest {
	private static final byte[] GAME = new byte[300_000];

	@TempDir Path dir;
	private HttpServer server;
	private URI page;
	private String hash;

	@BeforeEach void serve() throws IOException {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		String here = "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort();
		page = URI.create(here + "/moved");
		server.createContext("/moved", x -> {
			x.getResponseHeaders().add("Location", here + "/game");
			x.sendResponseHeaders(302, -1);
			x.close();
		});
		server.createContext("/game", x -> {
			x.sendResponseHeaders(200, GAME.length);
			x.getResponseBody().write(GAME);
			x.close();
		});
		server.start();
		hash = GameLocator.sha256(Files.write(dir.resolve("same"), GAME));
	}

	@AfterEach void end() { server.stop(0); }

	private static List<String> in(Path folder) throws IOException {
		try (Stream<Path> s = Files.list(folder)) {
			return s.map(p -> p.getFileName().toString()).toList();
		}
	}

	@Test void itArrivesWhole() throws Exception {
		double[] last = {0};
		Path to = new Download(Download.NAME, page, hash, GAME.length).into(List.of(dir.resolve("a")), d -> last[0] = d);
		assertEquals(dir.resolve("a").resolve(Download.NAME), to);
		assertArrayEquals(GAME, Files.readAllBytes(to));
		assertEquals(1, last[0]);
		assertEquals(List.of(Download.NAME), in(dir.resolve("a")));
	}

	@Test void anythingElseIsThrownAway() throws Exception {
		Path a = dir.resolve("a");
		assertThrows(IOException.class, () -> new Download(Download.NAME, page, "00", GAME.length).into(List.of(a), d -> {}));
		assertThrows(IOException.class, () -> new Download(Download.NAME, page, hash, 1000).into(List.of(a), d -> {}));
		assertThrows(IOException.class, () -> new Download(Download.NAME, page.resolve("/none"), hash, GAME.length).into(List.of(a), d -> {}));
		Download stopped = new Download(Download.NAME, page, hash, GAME.length);
		assertThrows(IOException.class, () -> stopped.into(List.of(a), d -> stopped.stop()));
		assertEquals(List.of(), in(a));
	}

	@Test void whatIsThereIsLeftAlone() throws Exception {
		Path a = Files.createDirectories(dir.resolve("a")), b = dir.resolve("b");
		Files.writeString(a.resolve(Download.NAME), "of the player");
		assertEquals(b.resolve(Download.NAME), new Download(Download.NAME, page, hash, GAME.length).into(List.of(a, b), d -> {}));
		assertEquals("of the player", Files.readString(a.resolve(Download.NAME)));
	}

	@Test void theNextFolderIsTakenWhereNobodyMayWrite() throws Exception {
		Path file = Files.writeString(dir.resolve("file"), "not a folder"), b = dir.resolve("b");
		assertEquals(b.resolve(Download.NAME), new Download(Download.NAME, page, hash, GAME.length).into(List.of(file, b), d -> {}));
	}

	@Test void theRealOneIsAGameThatWorks() throws Exception {
		var game = new java.util.Properties();
		try (var in = Download.class.getResourceAsStream("/game.properties")) { game.load(in); }
		assertEquals(Download.VERSION, GameLocator.supported().getProperty(game.getProperty("sha256")));
	}
}
