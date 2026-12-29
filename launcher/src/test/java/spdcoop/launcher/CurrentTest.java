package spdcoop.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CurrentTest {
	private static final String BASE = "0123456789abcdef", USE = "fedcba9876543210";

	@TempDir Path dir;

	@Test void anUpdateIsUsedWhileItIsWhole() throws Exception {
		File bundles = dir.toFile();
		assertNull(Current.of(bundles, BASE));
		Path mod = dir.resolve(USE).resolve("mods/a.jar");
		Files.createDirectories(mod.getParent());
		Files.write(mod, new byte[12]);
		Files.writeString(dir.resolve(Current.FILE), "on=" + BASE + "\nuse=" + USE + "\nbuild=9\nfile.0=12 mods/a.jar\n");
		assertEquals(USE, Current.of(bundles, BASE).name);
		assertEquals(9, Current.of(bundles, BASE).build);
		assertNull(Current.of(bundles, "0000000000000000"), "another program was downloaded since");
		Files.write(mod, new byte[11]);
		assertNull(Current.of(bundles, BASE));
		Files.delete(mod);
		assertNull(Current.of(bundles, BASE));
	}
}
