package spdcoop.launcher;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** The folder an update has put together, which is used in place of the one that came with this program. Written by spdcoop.loader.Updates. */
final class Current {
	static final String FILE = "current.properties";

	final String name;
	final int build;

	private Current(String name, int build) {
		this.name = name;
		this.build = build;
	}

	/** Null if there is none for the program that brought {@code base}, or something of it is missing. Whoever downloads a newer one gets just that. */
	static Current of(File bundles, String base) {
		Properties p = new Properties();
		try (InputStream in = new FileInputStream(new File(bundles, FILE))) {
			p.load(in);
			String name = p.getProperty("use", "");
			if (!base.equals(p.getProperty("on")) || !name.matches("[0-9a-f]{16}") || !p.containsKey("file.0")) return null;
			for (int i = 0; p.containsKey("file." + i); i++) {
				String[] f = p.getProperty("file." + i).split(" ", 2);
				if (new File(new File(bundles, name), f[1]).length() != Long.parseLong(f[0])) return null;
			}
			return new Current(name, Integer.parseInt(p.getProperty("build")));
		} catch (IOException | RuntimeException e) {
			return null;
		}
	}
}
