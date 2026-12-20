package spdcoop.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GameLocatorTest {

	@TempDir
	Path dir;

	@Test
	void sha256OfAbcMatchesKnownDigest() throws IOException {
		Path file = dir.resolve("abc.txt");
		Files.writeString(file, "abc", StandardCharsets.US_ASCII);
		assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
				GameLocator.sha256(file));
	}

	@Test
	void supportedListsHashOfVersion404() {
		Properties known = GameLocator.supported();
		assertNotNull(known);
		assertEquals("4.0.4", known.getProperty("1e98d7d7b15034c1853f83a177bb92fb2244810686fbfb259cc2f1197e0a8d7f"));
	}

	@Test
	void checkOnEmptyDirectoryFailsWithNoGameJarFound() throws IOException {
		GameLocator.NotFound e = assertThrows(GameLocator.NotFound.class, () -> GameLocator.check(dir));
		assertTrue(e.getMessage().contains("No game jar found"), "unexpected message: " + e.getMessage());
	}

	@Test
	void checkOnUnknownJarReportsUnsupportedAndItsHash() throws IOException {
		Path jar = dir.resolve("unknown.jar");
		Files.writeString(jar, "not the real game", StandardCharsets.UTF_8);
		String hash = GameLocator.sha256(jar);
		GameLocator.NotFound e = assertThrows(GameLocator.NotFound.class, () -> GameLocator.check(jar));
		assertTrue(e.getMessage().contains("not supported"), "unexpected message: " + e.getMessage());
		assertTrue(e.getMessage().contains("4.0.4"), "unexpected message: " + e.getMessage());
		assertTrue(e.getMessage().contains(hash), "unexpected message: " + e.getMessage());
	}

	@Test
	void checkFindsJarInsideAppSubdirectory() throws IOException {
		Path app = Files.createDirectories(dir.resolve("app"));
		Path jar = Files.writeString(app.resolve("desktop-9.9.9.jar"), "fake jar", StandardCharsets.UTF_8);
		GameLocator.NotFound e = assertThrows(GameLocator.NotFound.class, () -> GameLocator.check(dir));
		assertTrue(e.getMessage().contains("desktop-9.9.9.jar"), "unexpected message: " + e.getMessage());
		assertTrue(e.getMessage().contains(jar.getFileName().toString()), "unexpected message: " + e.getMessage());
	}

	@Test
	void checkFindsJarDirectlyInDirectory() throws IOException {
		Path jar = Files.writeString(dir.resolve("desktop-9.9.9.jar"), "fake jar", StandardCharsets.UTF_8);
		GameLocator.NotFound e = assertThrows(GameLocator.NotFound.class, () -> GameLocator.check(dir));
		assertTrue(e.getMessage().contains("desktop-9.9.9.jar"), "unexpected message: " + e.getMessage());
		assertTrue(e.getMessage().contains(jar.getFileName().toString()), "unexpected message: " + e.getMessage());
	}

	@Test
	void locateWithoutArgumentOrConfigTellsUserToPassGameOption() throws IOException {
		GameLocator.NotFound e = assertThrows(GameLocator.NotFound.class, () -> GameLocator.locate(null, dir, false));
		assertTrue(e.getMessage().contains("--game"), "unexpected message: " + e.getMessage());
	}

	@Test
	void locateWithStaleConfigReportsSavedLocationNoLongerWorks() throws IOException {
		Path config = Files.createDirectories(dir.resolve("config")).resolve("game-path.txt");
		Files.writeString(config, dir.resolve("gone.jar").toString());
		GameLocator.NotFound e = assertThrows(GameLocator.NotFound.class, () -> GameLocator.locate(null, dir, false));
		assertTrue(e.getMessage().contains("no longer works"), "unexpected message: " + e.getMessage());
	}
}
