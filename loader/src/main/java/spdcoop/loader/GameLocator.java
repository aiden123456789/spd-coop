package spdcoop.loader;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Properties;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;

/** Locates the original game's jar and checks that it is a version the mods were written for. */
final class GameLocator {
	record Game(Path jar, String version) {}

	static final class NotFound extends Exception {
		private static final long serialVersionUID = 1L;
		NotFound(String message) { super(message); }
	}

	private static final String CONFIG = "config/game-path.txt";

	private GameLocator() {}

	static Game locate(String argument, Path dir, boolean mayAsk) throws NotFound {
		if (argument != null) return check(Path.of(argument));
		Path config = dir.resolve(CONFIG);
		if (Files.isRegularFile(config)) {
			try {
				return check(Path.of(Files.readString(config).trim()));
			} catch (NotFound | IOException | RuntimeException e) {
				if (!mayAsk) throw new NotFound("The saved game location no longer works: " + e.getMessage());
			}
		}
		if (!mayAsk || GraphicsEnvironment.isHeadless())
			throw new NotFound("Start with --game <path to your copy of the game>.");
		Game chosen = ask();
		try {
			Files.createDirectories(config.getParent());
			Files.writeString(config, chosen.jar().toString());
		} catch (IOException e) {
			System.err.println("Could not remember the game location: " + e);
		}
		return chosen;
	}

	/** Accepts the standalone jar, or the folder of the official desktop download. */
	static Game check(Path path) throws NotFound {
		Path jar = findJar(path);
		if (jar == null) throw new NotFound("No game jar found at " + path);
		String hash;
		try {
			hash = sha256(jar);
		} catch (IOException e) {
			throw new NotFound("Could not read " + jar + ": " + e.getMessage());
		}
		Properties known = supported();
		String version = known.getProperty(hash);
		if (version == null) {
			throw new NotFound("This copy of the game is not supported: " + jar
					+ "\nSupported: official GitHub release " + String.join(", ", new java.util.TreeSet<>(known.values().stream().map(Object::toString).toList()))
					+ "\nIts SHA-256 is " + hash);
		}
		return new Game(jar.toAbsolutePath().normalize(), version);
	}

	private static Path findJar(Path path) {
		if (Files.isRegularFile(path)) return path;
		for (Path dir : new Path[] {path.resolve("app"), path}) {
			if (!Files.isDirectory(dir)) continue;
			try (DirectoryStream<Path> s = Files.newDirectoryStream(dir, "desktop-*.jar")) {
				for (Path p : s) return p;
			} catch (IOException e) {
				return null;
			}
		}
		return null;
	}

	static Properties supported() {
		Properties p = new Properties();
		try (InputStream in = GameLocator.class.getResourceAsStream("/supported-games.properties")) {
			p.load(in);
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
		return p;
	}

	static String sha256(Path file) throws IOException {
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			try (InputStream in = new DigestInputStream(Files.newInputStream(file), md)) {
				in.transferTo(java.io.OutputStream.nullOutputStream());
			}
			return HexFormat.of().formatHex(md.digest());
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Game ask() throws NotFound {
		JFileChooser chooser = new JFileChooser();
		chooser.setDialogTitle("Choose your game folder or desktop jar");
		chooser.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
		if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) throw new NotFound("No game was chosen.");
		return check(chooser.getSelectedFile().toPath());
	}

	static void showError(String message) {
		if (!GraphicsEnvironment.isHeadless())
			JOptionPane.showMessageDialog(null, message, "spd-coop", JOptionPane.ERROR_MESSAGE);
	}
}
