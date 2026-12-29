package spdcoop.loader;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The folders in which the game is looked for, and those a download goes to, the first that takes it. */
record Places(List<Path> look, List<Path> put) {
	/** In the launcher's own folder. */
	private static final String GAME = "game";
	/** Set by the program that starts the apps with a Java of their own: where it is itself. */
	static final String APP = "jpackage.app-path";

	/** {@code app}: that program, or null for the release jar, which lies in {@code beside}. */
	static Places of(String app, String os, Path beside, Path home) {
		Path own = home.resolve(GAME);
		if (app == null) return new Places(List.of(beside, own), List.of(beside, own));
		String name = os.toLowerCase(Locale.ROOT);
		// spd-coop.app/Contents/MacOS/spd-coop, spd-coop/bin/spd-coop, spd-coop/spd-coop.exe
		int up = name.startsWith("mac") ? 4 : name.startsWith("windows") ? 1 : 2;
		Path folder = Path.of(app).toAbsolutePath();
		for (int i = 0; i < up && folder != null; i++) folder = folder.getParent();
		List<Path> look = new ArrayList<>();
		if (folder != null) {
			look.add(folder);
			if (!name.startsWith("mac") && folder.getParent() != null) look.add(folder.getParent()); // a Mac's app has no folder of its own
		}
		look.add(own);
		// Not beside the app: whoever gets a newer one throws the old folder away.
		return new Places(List.copyOf(look), List.of(own));
	}

	/** The first game that works, or null. */
	GameLocator.Game find(java.util.Set<String> refused) {
		for (Path p : look) {
			GameLocator.Game g = GameLocator.beside(p, refused);
			if (g != null) return g;
		}
		return null;
	}
}
