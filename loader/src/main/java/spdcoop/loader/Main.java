package spdcoop.loader;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.impl.launch.knot.Knot;

/** Finds the player's own copy of the game, then hands over to Fabric Loader. */
public final class Main {
	private Main() {}

	public static void main(String[] args) {
		String game = null;
		List<String> rest = new ArrayList<>();
		for (int i = 0; i < args.length; i++) {
			if (args[i].equals("--game") && i + 1 < args.length) game = args[++i];
			else if (args[i].equals("--headless") && i + 1 < args.length) SpdGameProvider.entrypoint = args[++i];
			else rest.add(args[i]);
		}
		boolean headless = SpdGameProvider.entrypoint != null;
		Path dir = Path.of("").toAbsolutePath();
		try {
			SpdGameProvider.game = GameLocator.locate(game, dir, !headless);
		} catch (GameLocator.NotFound e) {
			System.err.println(e.getMessage());
			if (!headless) GameLocator.showError(e.getMessage());
			System.exit(2);
		}
		// There is no separate "server" build of this game, so everything runs as the client side.
		Knot.launch(rest.toArray(String[]::new), EnvType.CLIENT);
	}
}
