package spdcoop.controller.sdl;

import com.sun.jna.Library;
import com.sun.jna.Native;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;

/** Unpacks SDL for this computer from our jar and loads it. The build puts it there. */
final class SdlLibrary {
	private SdlLibrary() {}

	static Sdl3 load() throws IOException {
		String own = System.getProperty("spdcoop.sdl"); // another copy, for testing
		Path file = own != null ? Path.of(own) : unpack();
		return Native.load(file.toAbsolutePath().toString(), Sdl3.class, Map.of(Library.OPTION_STRING_ENCODING, "UTF-8"));
	}

	private static Path unpack() throws IOException {
		String os = System.getProperty("os.name").toLowerCase(Locale.ROOT), arch = System.getProperty("os.arch").toLowerCase(Locale.ROOT);
		if (!arch.equals("amd64") && !arch.equals("x86_64")) throw new IOException("no SDL for " + os + " on " + arch);
		String name = os.startsWith("windows") ? "windows-x64/SDL3.dll" : os.startsWith("linux") ? "linux-x64/libSDL3.so" : null;
		if (name == null) throw new IOException("no SDL for " + os);
		byte[] data;
		try (InputStream in = SdlLibrary.class.getResourceAsStream("/spdcoop/sdl/" + name)) {
			if (in == null) throw new IOException("SDL is missing from the mod");
			data = in.readAllBytes();
		}
		// Beside the game, where the next start finds it again.
		Path to = Path.of("native").resolve(name).toAbsolutePath();
		try {
			if (Files.exists(to) && Arrays.equals(Files.readAllBytes(to), data)) return to;
			Files.createDirectories(to.getParent());
			return Files.write(to, data);
		} catch (IOException e) { // the game's folder may be read-only
			return Files.write(Files.createTempDirectory("spdcoop").resolve(to.getFileName()), data);
		}
	}
}
