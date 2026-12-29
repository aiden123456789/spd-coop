package spdcoop.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PlacesTest {
	@TempDir Path dir;

	private Places of(String app, String os) { return Places.of(app == null ? null : dir.resolve(app).toString(), os, dir.resolve("jar"), dir.resolve("home")); }

	@Test void theJarHasTheGameBesideIt() {
		Places p = of(null, "Windows 11");
		assertEquals(List.of(dir.resolve("jar"), dir.resolve("home/game")), p.look());
		assertEquals(p.look(), p.put());
	}

	@Test void anAppHasItBesideItsFolderToo() {
		List<Path> both = List.of(dir.resolve("get/spd-coop"), dir.resolve("get"), dir.resolve("home/game"));
		assertEquals(both, of("get/spd-coop/spd-coop.exe", "Windows 11").look());
		assertEquals(both, of("get/spd-coop/bin/spd-coop", "Linux").look());
		assertEquals(List.of(dir.resolve("get"), dir.resolve("home/game")), of("get/spd-coop.app/Contents/MacOS/spd-coop", "Mac OS X").look());
	}

	@Test void aNewerAppKeepsTheGame() {
		assertEquals(List.of(dir.resolve("home/game")), of("get/spd-coop/spd-coop.exe", "Windows 11").put());
	}
}
